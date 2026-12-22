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

import fr.paris.lutece.plugins.document.business.attributes.DocumentAttribute;
import fr.paris.lutece.portal.service.util.AppException;
import fr.paris.lutece.util.sql.DAOUtil;
import fr.paris.lutece.util.sql.TransactionManager;
import jakarta.enterprise.context.ApplicationScoped;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * This class provides Data Access methods for Rule objects
 */
@ApplicationScoped
public final class RuleDAO implements IRuleDAO
{
    // Constants
    private static final String SQL_QUERY_SELECT = "SELECT id_rule, rule_type FROM document_rule WHERE id_rule = ?  ";
    private static final String SQL_QUERY_SELECT_ATTRIBUTES = "SELECT attr_name , attr_value FROM document_rule_attr WHERE id_rule = ?";
    private static final String SQL_QUERY_INSERT = "INSERT INTO document_rule ( rule_type ) VALUES ( ? ) ";
    private static final String SQL_QUERY_INSERT_ATTRIBUTE = " INSERT INTO document_rule_attr ( id_rule, attr_name , attr_value ) VALUES ( ?, ?, ? ) ";
    private static final String SQL_QUERY_DELETE = "DELETE FROM document_rule WHERE id_rule = ?  ";
    private static final String SQL_QUERY_DELETE_ATTRIBUTES = "DELETE FROM document_rule_attr WHERE id_rule = ?  ";
    private static final String SQL_QUERY_SELECTALL = "SELECT r.id_rule, r.rule_type, a.attr_name, a.attr_value FROM document_rule r "
            + " LEFT JOIN document_rule_attr a ON a.id_rule = r.id_rule ";
    private static final String SQL_FILTER_RULE_TYPE = " WHERE r.rule_type = ? ";
    private static final String SQL_ORDER_BY_RULE = " ORDER BY r.id_rule ";

    /**
     * Insert a new record in the table.
     *
     * @param rule
     *            The rule object
     */
    @Override
    public synchronized void insert( Rule rule )
    {
        // the rule and its attributes are written in one transaction : a document event never reads a rule without its attributes
        TransactionManager.beginTransaction( null );

        try
        {
            insertRule( rule );
            insertAttributes( rule );
            TransactionManager.commitTransaction( null );
        }
        catch( Exception e )
        {
            TransactionManager.rollBack( null, e );
            throw new AppException( e.getMessage( ), e );
        }
    }

    /**
     * Insert the rule record, without its attributes
     *
     * @param rule
     *            The rule object
     */
    private void insertRule( Rule rule )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, Statement.RETURN_GENERATED_KEYS ) )
        {
            daoUtil.setString( 1, rule.getRuleTypeId( ) );

            daoUtil.executeUpdate( );
            

            if ( daoUtil.nextGeneratedKey( ) )
            {
            	rule.setId( daoUtil.getGeneratedKeyInt( 1 ) );
            }
        }
    }

    /**
     * Insert a new record in the table.
     *
     * @param rule
     *            The rule object
     */
    private void insertAttributes( Rule rule )
    {
        String [ ] attributes = rule.getAttributesList( );

        for ( int i = 0; i < attributes.length; i++ )
        {
            String strAttributeValue = rule.getAttribute( attributes [i] );
            try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT_ATTRIBUTE ) )
            {
                daoUtil.setInt( 1, rule.getId( ) );
                daoUtil.setString( 2, attributes[i] );
                daoUtil.setString( 3, strAttributeValue );

                daoUtil.executeUpdate( );
            }
        }
    }

    /**
     * Load the data of Rule from the table
     *
     * @param nRuleId
     *            The identifier of Rule
     * @param ruleTypesSet
     *            The rule type set object
     * @return the instance of the Rule
     */
    @Override
    public Rule load( int nRuleId, IRuleTypesSet ruleTypesSet )
    {
        Rule rule = null;
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT ) )
        {
            daoUtil.setInt( 1, nRuleId );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                String strRuleTypeId = daoUtil.getString( 2 );
                rule = ruleTypesSet.newInstance( strRuleTypeId );

                if ( rule != null )
                {
                    rule.setId( nRuleId );
                    rule.setRuleTypeId( strRuleTypeId );
                    loadAttributes( rule );
                }
            }
        }
        return rule;
    }

    /**
     * Load the attributes
     * 
     * @param rule
     *            The Rule object
     */
    private void loadAttributes( Rule rule )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_ATTRIBUTES ) )
        {
            daoUtil.setInt( 1, rule.getId( ) );
            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                rule.setAttribute( daoUtil.getString( 1 ), daoUtil.getString( 2 ) );
            }
        }
    }

    /**
     * Delete a record from the table
     * 
     * @param nRuleId
     *            The Rule Id
     */
    @Override
    public void delete( int nRuleId )
    {
        TransactionManager.beginTransaction( null );

        try
        {
            deleteAttributes( nRuleId );

            try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE ) )
            {
                daoUtil.setInt( 1, nRuleId );

                daoUtil.executeUpdate( );
            }

            TransactionManager.commitTransaction( null );
        }
        catch( Exception e )
        {
            TransactionManager.rollBack( null, e );
            throw new AppException( e.getMessage( ), e );
        }
    }

    /**
     * Delete a record from the table
     * 
     * @param nRuleId
     *            The Rule Id
     */
    private void deleteAttributes( int nRuleId )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE_ATTRIBUTES ) )
        {
            daoUtil.setInt( 1, nRuleId );

            daoUtil.executeUpdate( );
        }
    }

    /**
     * Update the record in the table
     * 
     * @param rule
     *            The reference of rule
     */
    @Override
    public void store( Rule rule )
    {
        // Just update attributes, in one transaction
        TransactionManager.beginTransaction( null );

        try
        {
            deleteAttributes( rule.getId( ) );
            insertAttributes( rule );
            TransactionManager.commitTransaction( null );
        }
        catch( Exception e )
        {
            TransactionManager.rollBack( null, e );
            throw new AppException( e.getMessage( ), e );
        }
    }

    /**
     * Load the list of rules
     * 
     * @param ruleTypesSet
     *            The ruleTypeSet
     * @return The Collection of the Rules
     */
    @Override
    public List<Rule> selectRuleList( IRuleTypesSet ruleTypesSet )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECTALL + SQL_ORDER_BY_RULE ) )
        {
            daoUtil.executeQuery( );

            return readRules( daoUtil, ruleTypesSet );
        }
    }

    /**
     * Reads the rules with their attributes from one query (rule, rule type, attribute name, attribute value), so that the
     * list is a consistent snapshot even while another request creates or removes a rule
     *
     * @param daoUtil
     *            The executed query
     * @param ruleTypesSet
     *            The rule types set
     * @return The rules, without the rules of an unknown type
     */
    private List<Rule> readRules( DAOUtil daoUtil, IRuleTypesSet ruleTypesSet )
    {
        Map<Integer, Rule> mapRules = new LinkedHashMap<>( );

        while ( daoUtil.next( ) )
        {
            int nRuleId = daoUtil.getInt( 1 );
            Rule rule = mapRules.get( nRuleId );

            if ( rule == null && !mapRules.containsKey( nRuleId ) )
            {
                String strRuleTypeId = daoUtil.getString( 2 );
                rule = ruleTypesSet.newInstance( strRuleTypeId );

                if ( rule != null )
                {
                    rule.setId( nRuleId );
                    rule.setRuleTypeId( strRuleTypeId );
                }

                // an unknown rule type is kept as null in the map and left out of the list
                mapRules.put( nRuleId, rule );
            }

            String strAttributeName = daoUtil.getString( 3 );

            if ( rule != null && strAttributeName != null )
            {
                rule.setAttribute( strAttributeName, daoUtil.getString( 4 ) );
            }
        }

        List<Rule> listRules = new ArrayList<>( );

        for ( Rule rule : mapRules.values( ) )
        {
            if ( rule != null )
            {
                listRules.add( rule );
            }
        }

        return listRules;
    }

    /**
     * Load the list of rules specified by rule type key
     * 
     * @param strRuleTypeKey
     *            The rule type key
     * @param ruleTypesSet
     *            The rule types set
     * @return The Collection of the Rules
     */
    @Override
    public List<Rule> selectRuleListByRuleTypeKey( String strRuleTypeKey, IRuleTypesSet ruleTypesSet )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECTALL + SQL_FILTER_RULE_TYPE + SQL_ORDER_BY_RULE ) )
        {
            daoUtil.setString( 1, strRuleTypeKey );
            daoUtil.executeQuery( );

            return readRules( daoUtil, ruleTypesSet );
        }
    }
}
