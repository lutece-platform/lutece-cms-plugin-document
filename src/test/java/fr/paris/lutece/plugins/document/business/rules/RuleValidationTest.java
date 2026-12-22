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
package fr.paris.lutece.plugins.document.business.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * The creation of a rule refuses a missing or invalid space or state, with a message that exists in the bundles
 */
public class RuleValidationTest extends LuteceTestCase
{
    private static final String MOVE = "module.document.rulemovespace.message.create_rule_move_space.";
    private static final String NOTIFY = "module.document.rulenotifyusers.message.create_rule_notify_users.";
    private static final String SPACE_SOURCE = "1";
    private static final String SPACE_DESTINATION = "2";
    private static final String STATE = "1";
    private static final String UNKNOWN_ID = "999999";

    private static Rule moveSpaceRule( String strSource, String strDestination, String strState )
    {
        Rule rule = RuleHome.newInstance( "moveSpace" );
        rule.setAttribute( "id_space_source", strSource );
        rule.setAttribute( "id_space_destination", strDestination );
        rule.setAttribute( "id_state", strState );

        return rule;
    }

    private static Rule notifyUsersRule( String strSource, String strState, String strMailingList )
    {
        Rule rule = RuleHome.newInstance( "notifyUsers" );
        rule.setAttribute( "id_space_source", strSource );
        rule.setAttribute( "id_state", strState );
        rule.setAttribute( "id_mailinglist", strMailingList );

        return rule;
    }

    /**
     * Asserts the expected message key, and that this key is translated in English and in French
     */
    private static void assertError( String strExpectedKey, Rule rule )
    {
        assertEquals( strExpectedKey, rule.validateRule( ) );

        for ( Locale locale : new Locale [ ] { Locale.ENGLISH, Locale.FRENCH } )
        {
            String strMessage = I18nService.getLocalizedString( strExpectedKey, locale );
            assertNotEquals( "", strMessage, strExpectedKey + " has no " + locale + " translation" );
            assertNotEquals( strExpectedKey, strMessage, strExpectedKey + " has no " + locale + " translation" );
        }
    }

    @Test
    public void testMoveSpaceRuleValidation( )
    {
        assertNull( moveSpaceRule( SPACE_SOURCE, SPACE_DESTINATION, STATE ).validateRule( ) );

        assertError( MOVE + "errorNotSelectSpaceSource", moveSpaceRule( null, SPACE_DESTINATION, STATE ) );
        assertError( MOVE + "errorNotSelectSpaceSource", moveSpaceRule( "", SPACE_DESTINATION, STATE ) );
        assertError( MOVE + "errorNotSelectSpaceSource", moveSpaceRule( "abc", SPACE_DESTINATION, STATE ) );
        assertError( MOVE + "errorNotSelectSpaceDestination", moveSpaceRule( SPACE_SOURCE, null, STATE ) );
        assertError( MOVE + "errorNotSelectState", moveSpaceRule( SPACE_SOURCE, SPACE_DESTINATION, null ) );
        assertError( MOVE + "errorNotSelectState", moveSpaceRule( SPACE_SOURCE, SPACE_DESTINATION, "-1" ) );
        assertError( MOVE + "errorUnknownSpaceSource", moveSpaceRule( UNKNOWN_ID, SPACE_DESTINATION, STATE ) );
        assertError( MOVE + "errorUnknownSpaceDestination", moveSpaceRule( SPACE_SOURCE, UNKNOWN_ID, STATE ) );
        assertError( MOVE + "errorUnknownState", moveSpaceRule( SPACE_SOURCE, SPACE_DESTINATION, UNKNOWN_ID ) );
        assertError( MOVE + "errorSameSpace", moveSpaceRule( SPACE_SOURCE, SPACE_SOURCE, STATE ) );
    }

    @Test
    public void testNotifyUsersRuleValidation( )
    {
        assertNull( notifyUsersRule( SPACE_SOURCE, STATE, "1" ).validateRule( ) );

        assertError( NOTIFY + "errorNotSelectSpaceSource", notifyUsersRule( null, STATE, "1" ) );
        assertError( NOTIFY + "errorNotSelectSpaceSource", notifyUsersRule( "abc", STATE, "1" ) );
        assertError( NOTIFY + "errorMailingListId", notifyUsersRule( SPACE_SOURCE, STATE, "none" ) );
        assertError( NOTIFY + "errorNotSelectState", notifyUsersRule( SPACE_SOURCE, null, "1" ) );
        assertError( NOTIFY + "errorUnknownSpaceSource", notifyUsersRule( UNKNOWN_ID, STATE, "1" ) );
        assertError( NOTIFY + "errorUnknownState", notifyUsersRule( SPACE_SOURCE, UNKNOWN_ID, "1" ) );
    }
}
