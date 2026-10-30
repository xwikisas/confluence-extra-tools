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

import java.net.URI;

import org.xwiki.rendering.test.integration.Initialized;
import org.xwiki.rendering.test.integration.Scope;
import org.xwiki.rendering.test.integration.junit5.RenderingTest;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.annotation.AllComponents;
import org.xwiki.test.mockito.MockitoComponentManager;
import org.xwiki.url.URLSecurityManager;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Run all tests found in {@code *.test} files (following the {@code confluencestyle*.test} naming pattern) located in
 * the classpath. These {@code *.test} files must follow the conventions described in
 * {@link org.xwiki.rendering.test.integration.TestDataParser}.
 *
 * @version $Id$
 */
@AllComponents
@Scope(pattern = "confluencestyle.*\\.test")
public class IntegrationTests extends RenderingTest
{
    @Initialized
    public void initializeTestComponents(MockitoComponentManager componentManager) throws Exception
    {
        URLSecurityManager urlSecurityManager = componentManager.registerMockComponent(URLSecurityManager.class);
        // Some URLs are allowed, while the others (e.g. a code injection attempt like "javascript:alert(1)") are
        // rejected by the URL security configuration (as if the URL was not in the trusted domains configured in
        // xwiki.properties).
        when(urlSecurityManager.parseToSafeURI("https://example.org/sheet.css"))
            .thenReturn(new URI("https://example.org/sheet.css"));
        when(urlSecurityManager.parseToSafeURI("/xwiki/bin/view/Main/WebHome"))
            .thenReturn(new URI("/xwiki/bin/view/Main/WebHome"));
        when(urlSecurityManager.parseToSafeURI("http://evil.example.org/sheet.css"))
            .thenThrow(new SecurityException("Not trusted"));
        when(urlSecurityManager.parseToSafeURI("https://example.org/sheet.css?lang=fr&sect=2"))
            .thenReturn(new URI("https://example.org/sheet.css?lang=fr&sect=2"));

        ContextualAuthorizationManager authorizationManager =
            componentManager.registerMockComponent(ContextualAuthorizationManager.class);
        when(authorizationManager.hasAccess(Right.EDIT)).thenReturn(true);
    }
}



