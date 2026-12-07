/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package com.xwiki.confluenceextra.macros.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.block.RawBlock;
import org.xwiki.rendering.macro.AbstractMacro;
import org.xwiki.rendering.macro.MacroExecutionException;
import org.xwiki.rendering.macro.descriptor.DefaultContentDescriptor;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.rendering.transformation.MacroTransformationContext;
import org.xwiki.xml.XMLUtils;

/**
 * Confluence Macro bridge for style.
 * The macro content is CSS that is meant to be output as-is inside a {@code <style>} element. Since {@code <style>}
 * is an HTML raw text element, the CSS must not be HTML-escaped (that would break CSS selectors like
 * {@code div > p}). But since the content is provided by whoever uses the macro on a page, we make sure it cannot
 * terminate the {@code <style>} element: in a raw text element, the only way to do that is a {@code </} sequence, so
 * we neutralize it with {@code <\/}, which is inert at the HTML level and has no effect at the CSS level (it's a
 * valid CSS escape sequence when it occurs inside CSS strings).
 *
 * @version $Id$
 * @since 1.0.1
 */
@Component
@Singleton
@Named(ConfluenceStyleMacro.ID)
public class ConfluenceStyleMacro extends AbstractMacro<ConfluenceStyleMacroParameters>
{
    /**
     * The identifier of the macro.
     */
    public static final String ID = "confluence_style";

    private static final String STYLE_ELEMENT_START = "<style>";

    private static final String STYLE_ELEMENT_END = "</style>";

    /**
     * The neutralized form of the {@code "</"} sequence: escaping the slash prevents an HTML parser from seeing an
     * end tag opening, while {@code \/} is a valid CSS escape sequence for {@code /} inside CSS strings, so the CSS
     * is left semantically unchanged.
     */
    private static final String ESCAPED_END_TAG_OPEN = "<\\/";

    private static final String LINK_ELEMENT_FORMAT = "<link rel=\"stylesheet\" href=\"%s\" />";

    /**
     * Constructor.
     */
    public ConfluenceStyleMacro()
    {
        super("Confluence bridge for style", "Handles the transition of the Confluence style macro.",
            new DefaultContentDescriptor("The CSS styles to apply to the page.", false, String.class),
            ConfluenceStyleMacroParameters.class);
        setDefaultCategories(Set.of("Confluence"));
    }

    @Override
    public boolean supportsInlineMode()
    {
        return false;
    }

    @Override
    public List<Block> execute(ConfluenceStyleMacroParameters parameters, String content,
        MacroTransformationContext context) throws MacroExecutionException
    {
        // The previous implementation of this macro (a wiki macro) was executed in a restricted rendering context
        // when used in comments (the content of comments is rendered with Document#getRenderedContentRestricted)
        // Thus we don't execute the macro at all when the rendering context is restricted.
        if (context.getTransformationContext().isRestricted()) {
            throw new MacroExecutionException(
                "The confluence_style macro is not allowed in a restricted context");
        }

        List<Block> blocks = new ArrayList<>();

        addStyleBlocks(content, blocks);
        addImportBlocks(parameters, blocks);

        return blocks;
    }

    private void addStyleBlocks(String content, List<Block> blocks)
    {
        String macroContent = content == null ? "" : content.trim();
        if (macroContent.isEmpty()) {
            return;
        }

        // Make sure the CSS cannot terminate the <style> element it's put into, which would allow injecting
        // arbitrary HTML (like a script element) in the page.
        String safeContent = macroContent.replace("</", ESCAPED_END_TAG_OPEN);

        blocks.add(new RawBlock(STYLE_ELEMENT_START + safeContent + STYLE_ELEMENT_END, Syntax.HTML_5_0));
    }

    private void addImportBlocks(ConfluenceStyleMacroParameters parameters, List<Block> blocks)
    {
        String importURL = parameters.getImport();
        if (importURL == null || importURL.trim().isEmpty()) {
            return;
        }

        String href = XMLUtils.escapeAttributeValue(importURL.trim());
        blocks.add(new RawBlock(String.format(LINK_ELEMENT_FORMAT, href), Syntax.HTML_5_0));
    }
}
