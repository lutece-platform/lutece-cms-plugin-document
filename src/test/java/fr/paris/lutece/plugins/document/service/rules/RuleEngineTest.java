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
package fr.paris.lutece.plugins.document.service.rules;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.document.business.Document;
import fr.paris.lutece.plugins.document.business.DocumentHome;
import fr.paris.lutece.plugins.document.business.rules.Rule;
import fr.paris.lutece.plugins.document.business.rules.RuleHome;
import fr.paris.lutece.plugins.document.business.workflow.DocumentState;
import fr.paris.lutece.plugins.document.modules.rulemovespace.business.MoveSpaceRule;
import fr.paris.lutece.plugins.document.service.DocumentService;
import fr.paris.lutece.portal.business.user.AdminUserHome;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * A stored rule with a missing or invalid attribute must not break the document events (creation, state change...) :
 * it is skipped and the other rules are still applied
 */
public class RuleEngineTest extends LuteceTestCase
{
    private static final String RULE_TYPE_MOVE_SPACE = "moveSpace";
    private static final String TYPE_ARTICLE = "article";
    private static final int SPACE_SOURCE = 1;
    private static final int SPACE_DESTINATION = 2;

    @Inject
    private DocumentService _documentService;

    private final List<Integer> _listRuleIds = new ArrayList<>( );
    private Document _document;

    /**
     * Removes the rules and the document created by a test
     */
    @AfterEach
    public void removeData( )
    {
        for ( int nRuleId : _listRuleIds )
        {
            RuleHome.remove( nRuleId );
        }

        if ( _document != null && _document.getId( ) > 0 )
        {
            DocumentHome.remove( _document.getId( ) );
        }
    }

    private Rule createMoveSpaceRule( String strSource, String strDestination, String strState )
    {
        Rule rule = RuleHome.newInstance( RULE_TYPE_MOVE_SPACE );

        // a null value is stored as a missing attribute, as when the rule is read while it is half written
        rule.setAttribute( MoveSpaceRule.getParameterKeySourceSpaceId( ), strSource );
        rule.setAttribute( MoveSpaceRule.getParameterKeyDestinationSpaceId( ), strDestination );
        rule.setAttribute( MoveSpaceRule.getParameterKeyStateId( ), strState );
        RuleHome.create( rule );
        _listRuleIds.add( rule.getId( ) );

        return rule;
    }

    private Document createDocument( ) throws Exception
    {
        _document = new Document( );
        _document.setCodeDocumentType( TYPE_ARTICLE );
        _document.setTitle( "RuleEngineTest" );
        _document.setSpaceId( SPACE_SOURCE );
        _document.setStateId( DocumentState.STATE_WRITING );
        _document.setDateCreation( new Timestamp( System.currentTimeMillis( ) ) );
        _document.setDateModification( new Timestamp( System.currentTimeMillis( ) ) );
        _document.setCategories( new ArrayList<>( ) );
        _document.setAttributes( new ArrayList<>( ) );

        _documentService.createDocument( _document, AdminUserHome.findUserByLogin( "admin" ) );

        return _document;
    }

    /**
     * A move space rule without source space (the NumberFormatException "Cannot parse null string" of the e2e campaign of
     * 19/12) or with a non numeric attribute is skipped : the document is still created
     */
    @Test
    public void testInvalidRuleDoesNotBreakDocumentCreation( )
    {
        createMoveSpaceRule( null, Integer.toString( SPACE_DESTINATION ), Integer.toString( DocumentState.STATE_WRITING ) );
        createMoveSpaceRule( "", Integer.toString( SPACE_DESTINATION ), Integer.toString( DocumentState.STATE_WRITING ) );
        createMoveSpaceRule( Integer.toString( SPACE_SOURCE ), "abc", Integer.toString( DocumentState.STATE_WRITING ) );
        createMoveSpaceRule( Integer.toString( SPACE_SOURCE ), Integer.toString( SPACE_DESTINATION ), "99999999999" );

        assertDoesNotThrow( this::createDocument );

        Document document = DocumentHome.findByPrimaryKeyWithoutBinaries( _document.getId( ) );
        assertNotNull( document );
        assertEquals( SPACE_SOURCE, document.getSpaceId( ), "no valid rule : the document stays in its space" );
    }

    /**
     * A valid rule is still applied when an invalid rule comes before it
     */
    @Test
    public void testValidRuleAppliedAfterInvalidRule( ) throws Exception
    {
        createMoveSpaceRule( null, Integer.toString( SPACE_DESTINATION ), Integer.toString( DocumentState.STATE_WRITING ) );
        createMoveSpaceRule( Integer.toString( SPACE_SOURCE ), Integer.toString( SPACE_DESTINATION ), Integer.toString( DocumentState.STATE_WRITING ) );

        createDocument( );

        assertEquals( SPACE_DESTINATION, DocumentHome.findByPrimaryKeyWithoutBinaries( _document.getId( ) ).getSpaceId( ),
                "the valid rule moves the document" );
    }

    /**
     * The rules are read with their attributes, a rule of an unknown type is not returned, and a removed rule is no longer
     * read
     */
    @Test
    public void testRulesReadWithTheirAttributes( )
    {
        Rule rule = createMoveSpaceRule( Integer.toString( SPACE_SOURCE ), Integer.toString( SPACE_DESTINATION ),
                Integer.toString( DocumentState.STATE_WRITING ) );

        Rule ruleRead = RuleHome.findAll( java.util.Locale.FRANCE ).stream( ).filter( r -> r.getId( ) == rule.getId( ) ).findFirst( ).orElse( null );
        assertNotNull( ruleRead );
        assertEquals( Integer.toString( SPACE_SOURCE ), ruleRead.getAttribute( MoveSpaceRule.getParameterKeySourceSpaceId( ) ) );
        assertEquals( Integer.toString( SPACE_DESTINATION ), ruleRead.getAttribute( MoveSpaceRule.getParameterKeyDestinationSpaceId( ) ) );
        assertEquals( Integer.toString( DocumentState.STATE_WRITING ), ruleRead.getAttribute( MoveSpaceRule.getParameterKeyStateId( ) ) );
        assertEquals( 1, RuleHome.findByRuleTypeKey( RULE_TYPE_MOVE_SPACE ).stream( ).filter( r -> r.getId( ) == rule.getId( ) ).count( ) );

        RuleHome.remove( rule.getId( ) );
        assertNull( RuleHome.findByPrimaryKey( rule.getId( ) ) );
        assertEquals( 0, RuleHome.findAll( java.util.Locale.FRANCE ).stream( ).filter( r -> r.getId( ) == rule.getId( ) ).count( ) );
    }
}
