/*
 * Copyright (c) 2002-2025, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.document.web.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.document.business.rules.RuleHome;
import fr.paris.lutece.portal.business.right.Right;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.business.user.AdminUserHome;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.security.ISecurityTokenService;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.web.constants.Messages;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.inject.Inject;

/**
 * The creation of a rule without a rule type, or with an unknown one, answers a message instead of failing
 */
public class DocumentRulesJspBeanTest extends LuteceTestCase
{
    private static final String ATTRIBUTE_ADMIN_USER = "lutece_admin_user";
    private static final String PARAMETER_RULE_TYPE_ID = "id_rule_type";
    private static final String ADMIN_MESSAGE_JSP = "jsp/admin/AdminMessage.jsp";
    private static final String TOKEN_ACTION = "jsp/admin/plugins/document/ManageRules.jsp";

    @Inject
    private DocumentRulesJspBean _instance;
    @Inject
    private ISecurityTokenService _securityTokenService;

    private MockHttpServletRequest newAdminRequest( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        AdminUser user = AdminUserHome.findUserByLogin( "admin" );
        user.setRoles( AdminUserHome.getRolesListForUser( user.getUserId( ) ) );
        Map<String, Right> mapRights = new HashMap<>( );
        Right right = new Right( );
        right.setId( DocumentRulesJspBean.RIGHT_RULES_MANAGEMENT );
        mapRights.put( DocumentRulesJspBean.RIGHT_RULES_MANAGEMENT, right );
        user.setRights( mapRights );
        user.setLocale( Locale.FRANCE );
        request.getSession( true ).setAttribute( ATTRIBUTE_ADMIN_USER, user );
        _instance.init( request, DocumentRulesJspBean.RIGHT_RULES_MANAGEMENT );
        _instance.setRuleSession( null );

        return request;
    }

    /**
     * The creation form without a rule type, or with an unknown one, shows the list of the rules
     */
    @Test
    public void testGetCreateRuleWithoutOrUnknownRuleType( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = newAdminRequest( );
        assertFalse( _instance.getCreateRule( request ).contains( ADMIN_MESSAGE_JSP ) );

        request.setParameter( PARAMETER_RULE_TYPE_ID, "unknown" );
        assertFalse( _instance.getCreateRule( request ).contains( ADMIN_MESSAGE_JSP ) );
    }

    /**
     * A creation posted with its token but without a rule type gives the mandatory fields message (NullPointerException
     * before)
     */
    @Test
    public void testDoCreateRuleWithoutRuleType( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = newAdminRequest( );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _securityTokenService.getToken( request, TOKEN_ACTION ) );

        String strResult = _instance.doCreateRule( request );

        assertTrue( strResult.contains( ADMIN_MESSAGE_JSP ), "An error message is expected, got : " + strResult );
        // the mandatory fields message, not the access denied of a missing token
        AdminMessage message = AdminMessageService.getMessage( request );
        assertEquals( I18nService.getLocalizedString( Messages.MANDATORY_FIELDS, Locale.FRANCE ), message.getText( Locale.FRANCE ) );
    }

    /**
     * Saving a rule in session without a rule type gives the mandatory fields message (NullPointerException before)
     */
    @Test
    public void testDoSaveRuleSessionWithoutRuleType( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = newAdminRequest( );

        String strResult = _instance.doSaveRuleSession( request );

        assertTrue( strResult.contains( ADMIN_MESSAGE_JSP ), "An error message is expected, got : " + strResult );
    }

    /**
     * A move space rule posted without state, or with an unknown source space, is refused with its message and is not
     * stored (a stored rule with a missing attribute made every document creation fail)
     */
    @Test
    public void testDoCreateMoveSpaceRuleWithMissingOrInvalidIds( ) throws AccessDeniedException
    {
        int nRulesBefore = RuleHome.findByRuleTypeKey( "moveSpace" ).size( );

        MockHttpServletRequest request = newAdminRequest( );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _securityTokenService.getToken( request, TOKEN_ACTION ) );
        request.setParameter( PARAMETER_RULE_TYPE_ID, "moveSpace" );
        request.setParameter( "id_space_source", "1" );
        request.setParameter( "id_space_destination", "2" );

        String strResult = _instance.doCreateRule( request );

        assertTrue( strResult.contains( ADMIN_MESSAGE_JSP ), "An error message is expected, got : " + strResult );
        assertEquals( I18nService.getLocalizedString( "module.document.rulemovespace.message.create_rule_move_space.errorNotSelectState", Locale.FRANCE ),
                AdminMessageService.getMessage( request ).getText( Locale.FRANCE ) );

        request = newAdminRequest( );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _securityTokenService.getToken( request, TOKEN_ACTION ) );
        request.setParameter( PARAMETER_RULE_TYPE_ID, "moveSpace" );
        request.setParameter( "id_space_source", "999999" );
        request.setParameter( "id_space_destination", "2" );
        request.setParameter( "id_state", "1" );

        strResult = _instance.doCreateRule( request );

        assertTrue( strResult.contains( ADMIN_MESSAGE_JSP ), "An error message is expected, got : " + strResult );
        assertEquals(
                I18nService.getLocalizedString( "module.document.rulemovespace.message.create_rule_move_space.errorUnknownSpaceSource", Locale.FRANCE ),
                AdminMessageService.getMessage( request ).getText( Locale.FRANCE ) );
        assertEquals( nRulesBefore, RuleHome.findByRuleTypeKey( "moveSpace" ).size( ), "No rule is stored" );
    }

    @Test
    public void testGetCreateRuleNominal( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = newAdminRequest( );
        request.setParameter( PARAMETER_RULE_TYPE_ID, "notifyUsers" );

        String strResult = _instance.getCreateRule( request );

        assertTrue( !strResult.contains( ADMIN_MESSAGE_JSP ), "The creation form is expected, got : " + strResult );
    }
}
