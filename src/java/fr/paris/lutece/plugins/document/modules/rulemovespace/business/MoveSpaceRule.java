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
package fr.paris.lutece.plugins.document.modules.rulemovespace.business;

import fr.paris.lutece.plugins.document.business.rules.AbstractRule;
import fr.paris.lutece.plugins.document.business.spaces.DocumentSpaceHome;
import fr.paris.lutece.plugins.document.business.workflow.DocumentState;
import fr.paris.lutece.plugins.document.business.workflow.DocumentStateHome;
import fr.paris.lutece.plugins.document.service.DocumentEvent;
import fr.paris.lutece.plugins.document.service.DocumentException;
import fr.paris.lutece.plugins.document.service.DocumentService;
import fr.paris.lutece.plugins.document.service.spaces.DocumentSpacesService;
import fr.paris.lutece.plugins.document.utils.IntegerUtils;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.util.ReferenceItem;
import fr.paris.lutece.util.html.HtmlTemplate;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;

import java.io.Serializable;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;


/**
 * This rule lets move a document from a space to another when the document's state is changing
 */
@Dependent
@Named("document.MoveSpaceRule")
public class MoveSpaceRule extends AbstractRule implements Serializable
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final long serialVersionUID = 1L;

    private static final String TEMPLATE_CREATE_RULE = "/admin/plugins/document/modules/rulemovespace/create_rule_move_space.html";
    private static final String MARK_STATES_LIST = "states_list";
    private static final String MARK_STATE_ID = "id_state";
    private static final String MARK_SPACE_SOURCE_PATH = "path_space_source";
    private static final String MARK_SPACE_SOURCE_ID = "id_space_source";
    private static final String MARK_SPACE_DESTINATION_PATH = "path_space_destination";
    private static final String MARK_SPACE_DESTINATION_ID = "id_space_destination";
    private static final String PARAMETER_SPACE_SOURCE_ID = "id_space_source";
    private static final String PARAMETER_SPACE_DESTINATION_ID = "id_space_destination";
    private static final String PARAMETER_STATE_ID = "id_state";
    private static final String PROPERTY_RULE_DESCRIPTION = "module.document.rulemovespace.ruleLiteral";
    private static final String PROPERTY_RULE_ERROR_NOT_SELECT_SPACE_SOURCE = "module.document.rulemovespace.message.create_rule_move_space.errorNotSelectSpaceSource";
    private static final String PROPERTY_RULE_ERROR_NOT_SELECT_SPACE_DESTINATION = "module.document.rulemovespace.message.create_rule_move_space.errorNotSelectSpaceDestination";
    private static final String PROPERTY_RULE_ERROR_NOT_SELECT_STATE = "module.document.rulemovespace.message.create_rule_move_space.errorNotSelectState";
    private static final String PROPERTY_RULE_ERROR_UNKNOWN_SPACE_SOURCE = "module.document.rulemovespace.message.create_rule_move_space.errorUnknownSpaceSource";
    private static final String PROPERTY_RULE_ERROR_UNKNOWN_SPACE_DESTINATION = "module.document.rulemovespace.message.create_rule_move_space.errorUnknownSpaceDestination";
    private static final String PROPERTY_RULE_ERROR_UNKNOWN_STATE = "module.document.rulemovespace.message.create_rule_move_space.errorUnknownState";
    private static final String PROPERTY_RULE_ERROR_SAME_SPACE = "module.document.rulemovespace.message.create_rule_move_space.errorSameSpace";
    private static final String PROPERTY_RULE_UNKNOWN_ERROR = "module.document.rulemovespace.message.create_rule_move_space.unknownError";
    private static final String PROPERTY_RULE_NAME = "module.document.rulemovespace.ruleName";
    private static String[] _attributes = { PARAMETER_SPACE_SOURCE_ID, PARAMETER_SPACE_DESTINATION_ID, PARAMETER_STATE_ID };
    
    @Inject
    private DocumentService _documentService;
    
    @Inject
    private DocumentSpacesService _documentSpacesService;

    /**
     * Gets the Rule name key
     * @return The Rule name key
     */
    @Override
    public String getNameKey(  )
    {
        return PROPERTY_RULE_NAME;
    }

    /**
     * Execute the rule
     * @param event The document event
     * @throws DocumentException raise when error occurs in event or rule
     */
    @Override
    public void apply( DocumentEvent event ) throws DocumentException
    {
        // a rule with a missing or invalid attribute is skipped (and logged once) : it must not break the document event
        if ( !hasValidIdAttributes( PARAMETER_SPACE_SOURCE_ID, PARAMETER_SPACE_DESTINATION_ID, PARAMETER_STATE_ID ) )
        {
            return;
        }

        int nSourceSpace = getIdAttribute( PARAMETER_SPACE_SOURCE_ID );
        int nDestinationSpace = getIdAttribute( PARAMETER_SPACE_DESTINATION_ID );
        int nState = getIdAttribute( PARAMETER_STATE_ID );

        if ( ( event.getStateId(  ) == nState ) && ( nSourceSpace != nDestinationSpace ) &&
                ( event.getSpaceId(  ) == nSourceSpace ) )
        {
            try
            {
                _documentService.moveDocument( event.getDocument(  ), event.getUser(  ), nDestinationSpace );
            }
            catch ( Exception e )
            {
                LOGGER.error( "Error in MoveSpaceRule event", e );
                throw new DocumentException( PROPERTY_RULE_UNKNOWN_ERROR );
            }
        }
    }

    /**
     * Gets a specific form to enter rule's attributes
     * @param user The current user
     * @param locale The current Locale
     * @return The HTML code of the form
     */
    @Override
    public String getCreateForm( AdminUser user, Locale locale )
    {
        Map<String, Object> model = new HashMap<String, Object>(  );

        //Collection listSpaces = DocumentSpaceHome.getDocumentSpaceList(  );
        Collection<ReferenceItem> listStates = DocumentStateHome.getDocumentStatesList( locale );
        //model.put( MARK_SPACES_LIST, listSpaces );
        model.put( MARK_STATES_LIST, listStates );

        if ( this.getAttribute( PARAMETER_STATE_ID ) != null )
        {
            model.put( MARK_STATE_ID, this.getAttribute( PARAMETER_STATE_ID ) );
        }

        if ( this.getAttribute( PARAMETER_SPACE_SOURCE_ID ) != null )
        {
            int nIdSpaceSource = getIdAttribute( PARAMETER_SPACE_SOURCE_ID );
            String strPathSpaceSource;

            if ( nIdSpaceSource != ID_INVALID )
            {
                model.put( MARK_SPACE_SOURCE_ID, nIdSpaceSource );
            }

            strPathSpaceSource = _documentSpacesService.getLabelSpacePath( nIdSpaceSource, user );
            model.put( MARK_SPACE_SOURCE_PATH, strPathSpaceSource );
        }

        if ( this.getAttribute( PARAMETER_SPACE_DESTINATION_ID ) != null )
        {
            int nIdSpaceDestination = getIdAttribute( PARAMETER_SPACE_DESTINATION_ID );
            String strPathSpaceDestination;

            if ( nIdSpaceDestination != ID_INVALID )
            {
                model.put( MARK_SPACE_DESTINATION_ID, nIdSpaceDestination );
            }

            strPathSpaceDestination = _documentSpacesService.getLabelSpacePath( nIdSpaceDestination, user );
            model.put( MARK_SPACE_DESTINATION_PATH, strPathSpaceDestination );
        }

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_RULE, locale, model );

        return template.getHtml(  );
    }

    /**
     * true if the user is authorized to view the rule
     * @param user the current user
     * @return true if the user is authorized to view the rule
     */
    @Override
    public boolean isAuthorized( AdminUser user )
    {
        int nSourceSpaceId = IntegerUtils.convert( getAttribute( PARAMETER_SPACE_SOURCE_ID ) );
        int nDestinationSpaceId = IntegerUtils.convert( getAttribute( PARAMETER_SPACE_DESTINATION_ID ) );

        if ( !_documentSpacesService.isAuthorizedViewByWorkgroup( nSourceSpaceId, user ) )
        {
            return false;
        }

        if ( !_documentSpacesService.isAuthorizedViewByWorkgroup( nDestinationSpaceId, user ) )
        {
            return false;
        }

        return true;
    }

    /**
     * Check the rule
     *
     * @return null if rule is valid, message if rule not valid
     */
    @Override
    public String validateRule(  )
    {
        int nSourceSpace = getIdAttribute( PARAMETER_SPACE_SOURCE_ID );
        int nDestinationSpace = getIdAttribute( PARAMETER_SPACE_DESTINATION_ID );
        int nState = getIdAttribute( PARAMETER_STATE_ID );

        if ( nSourceSpace == ID_INVALID )
        {
            return PROPERTY_RULE_ERROR_NOT_SELECT_SPACE_SOURCE;
        }

        if ( nDestinationSpace == ID_INVALID )
        {
            return PROPERTY_RULE_ERROR_NOT_SELECT_SPACE_DESTINATION;
        }

        if ( nState == ID_INVALID )
        {
            return PROPERTY_RULE_ERROR_NOT_SELECT_STATE;
        }

        if ( DocumentSpaceHome.findByPrimaryKey( nSourceSpace ) == null )
        {
            return PROPERTY_RULE_ERROR_UNKNOWN_SPACE_SOURCE;
        }

        if ( DocumentSpaceHome.findByPrimaryKey( nDestinationSpace ) == null )
        {
            return PROPERTY_RULE_ERROR_UNKNOWN_SPACE_DESTINATION;
        }

        if ( DocumentStateHome.findByPrimaryKey( nState ) == null )
        {
            return PROPERTY_RULE_ERROR_UNKNOWN_STATE;
        }

        if ( nSourceSpace == nDestinationSpace )
        {
            return PROPERTY_RULE_ERROR_SAME_SPACE;
        }

        return null;
    }

    /**
     * Gets all attributes of the rule
     * @return attributes of the rule
     */
    @Override
    public String[] getAttributesList(  )
    {
        return _attributes;
    }

    /**
     * Gets the explicit text of the rule
     * @return The text of the rule
     */
    @Override
    public String getRule(  )
    {
        int nSourceSpaceId = IntegerUtils.convert( getAttribute( PARAMETER_SPACE_SOURCE_ID ) );
        String strSourceSpace = _documentSpacesService.getLabelSpacePath( nSourceSpaceId, getUser(  ) );
        int nDestinationSpaceId = IntegerUtils.convert( getAttribute( PARAMETER_SPACE_DESTINATION_ID ) );
        String strDestinationSpace = _documentSpacesService.getLabelSpacePath( nDestinationSpaceId, getUser(  ) );
        int nStateId = IntegerUtils.convert( getAttribute( PARAMETER_STATE_ID ) );
        DocumentState state = DocumentStateHome.findByPrimaryKey( nStateId );
        String strState = StringUtils.EMPTY;

        if ( state != null )
        {
            state.setLocale( getLocale(  ) );
            strState = state.getName(  );
        }

        // the description is HTML: its arguments are escaped
        String[] ruleArgs = { StringEscapeUtils.escapeHtml4( strSourceSpace ), StringEscapeUtils.escapeHtml4( strState ),
                StringEscapeUtils.escapeHtml4( strDestinationSpace ) };

        return I18nService.getLocalizedString( PROPERTY_RULE_DESCRIPTION, ruleArgs, getLocale(  ) );
    }

    /**
     * Get the parameter key for the source space Id
     * @return The parameter key
     */
    public static String getParameterKeySourceSpaceId(  )
    {
        return PARAMETER_SPACE_SOURCE_ID;
    }

    /**
     * Get the parameter key for the destination space Id
     * @return The parameter key
     */
    public static String getParameterKeyDestinationSpaceId(  )
    {
        return PARAMETER_SPACE_DESTINATION_ID;
    }

    /**
     * Get the parameter key for the state Id
     * @return The parameter key
     */
    public static String getParameterKeyStateId(  )
    {
        return PARAMETER_STATE_ID;
    }

    @Override
    public boolean equals( Object obj )
    {
        if ( obj == null )
        {
            return false;
        }

        if ( obj instanceof MoveSpaceRule )
        {
            MoveSpaceRule rule = (MoveSpaceRule) obj;

            if ( ( this.getAttribute( PARAMETER_SPACE_SOURCE_ID ) == null ) ||
                    ( this.getAttribute( PARAMETER_SPACE_DESTINATION_ID ) == null ) ||
                    ( this.getAttribute( PARAMETER_STATE_ID ) == null ) ||
                    ( rule.getAttribute( PARAMETER_SPACE_SOURCE_ID ) == null ) ||
                    ( rule.getAttribute( PARAMETER_SPACE_DESTINATION_ID ) == null ) ||
                    ( rule.getAttribute( PARAMETER_STATE_ID ) == null ) )
            {
                return false;
            }

            if ( this.getAttribute( PARAMETER_SPACE_SOURCE_ID ).equals( rule.getAttribute( PARAMETER_SPACE_SOURCE_ID ) ) &&
                    this.getAttribute( PARAMETER_SPACE_DESTINATION_ID )
                            .equals( rule.getAttribute( PARAMETER_SPACE_DESTINATION_ID ) ) &&
                    this.getAttribute( PARAMETER_STATE_ID ).equals( rule.getAttribute( PARAMETER_STATE_ID ) ) )
            {
                return true;
            }
        }

        return false;
    }
}
