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
package fr.paris.lutece.plugins.document.web.portlet;

import fr.paris.lutece.plugins.document.business.Document;
import fr.paris.lutece.plugins.document.business.DocumentTypeHome;
import fr.paris.lutece.plugins.document.business.portlet.DocumentPortlet;
import fr.paris.lutece.plugins.document.business.portlet.DocumentPortletHome;
import fr.paris.lutece.plugins.document.service.category.CategoryService;
import fr.paris.lutece.plugins.document.service.category.CategoryService.CategoryDisplay;
import fr.paris.lutece.plugins.document.service.publishing.PortletDocumentSelectionService;
import fr.paris.lutece.plugins.document.service.publishing.PublishingService;
import fr.paris.lutece.plugins.document.utils.IntegerUtils;
import fr.paris.lutece.portal.business.portlet.PortletHome;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.portal.web.cdi.mvc.Models;
import fr.paris.lutece.portal.web.portlet.PortletJspBean;
import fr.paris.lutece.util.html.HtmlTemplate;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;


/**
 * This class provides the user interface to manage Document Portlet
 */

@RequestScoped
@Named
public class DocumentPortletJspBean extends PortletJspBean
{
    ////////////////////////////////////////////////////////////////////////////
    // Constants

    // Right
    public static final String RIGHT_MANAGE_ADMIN_SITE = "CORE_ADMIN_SITE";

    /**
     * Generated serial version UID
     */
    private static final long serialVersionUID = -5162094873312077653L;
    private static final String MARK_DOCUMENT_TYPE_LIST = "document_type_list";
    private static final String MARK_CATEGORY_LIST = "category_list";
    private static final String MARK_CODE_TYPE_DOCUMENT = "code_type_document";
    private static final String PARAMETER_DOCUMENT_TYPE_CODE = "document_type_code";
    private static final String PARAMETER_CATEGORY = "categories";
    private static final String COMBO_DOCUMENT_LIST = "@combo_document@";
    private static final String PARAMETER_SEARCH_QUERY = "q";
    private static final String PARAMETER_SEARCH_PAGE = "page";
    private static final String MESSAGE_ERROR_DOCUMENT_NOT_PUBLISHABLE = "document.message.errorDocumentNotPublishable";
    private static final String COMBO_DOCUMENT_TYPE_LIST = "@combo_document_type@";
    private static final String COMBO_DOCUMENT_CATEGORY_LIST = "@combo_category_document@";
    private static final String TEMPLATE_NOT_FOUND = "admin/plugins/document/not_found.html";
    private static final String TEMPLATE_DOCUMENT_TYPE_LIST = "admin/plugins/document/portlet/document_type_list.html";
    private static final String TEMPLATE_CATEGORY_DOCUMENT_LIST = "admin/plugins/document/portlet/category_document_list.html";
    private static final String MESSAGE_ERROR_DOCUMENTS_MUST_BE_UNASSIGNED = "document.message.errorDocumentsMustBeUnassigned";

    @Inject
    private DocumentPortletHome _documentPortletHome;
    
    @Inject
    private PublishingService _publishingService;
    
    @Inject
    private CategoryService _categoryService;

    @Inject
    private PortletDocumentSelectionService _selectionService;
    
    @Inject
    Models _model;
    
    /**
     * Returns portlet's properties prefix
     *
     * @return prefix
     */
    public String getPropertiesPrefix(  )
    {
        return "portlet.document";
    }

    /**
     * Returns the Download portlet creation form
     *
     * @param request The http request
     * @return The HTML form
     */
    public String getCreate( HttpServletRequest request )
    {
        String strIdPage = request.getParameter( PARAMETER_PAGE_ID );
        String strIdPortletType = request.getParameter( PARAMETER_PORTLET_TYPE_ID );
        AdminUser user = getUser(  );

        HtmlTemplate template = getCreateTemplate( strIdPage, strIdPortletType );
        template.substitute( COMBO_DOCUMENT_TYPE_LIST, getDocumentTypesList( "" ) );
        template.substitute( COMBO_DOCUMENT_CATEGORY_LIST, getCategoryList( "", user ) );
        template.substitute( COMBO_DOCUMENT_LIST, getDocumentList( 0, user ) );

        return template.getHtml(  );
    }

    /**
     * Returns the Download portlet modification form
     *
     * @param request The Http request
     * @return The HTML form
     */
    public String getModify( HttpServletRequest request )
    {
        String strPortletId = request.getParameter( PARAMETER_PORTLET_ID );
        int nPortletId = IntegerUtils.convert( strPortletId );
        // an unknown id, or the id of a portlet of another type, gives the not found page (a cast of another type failed)
        if ( !( PortletHome.findByPrimaryKey( nPortletId ) instanceof DocumentPortlet portlet ) )
        {
            return AppTemplateService.getTemplate( TEMPLATE_NOT_FOUND, getLocale(  ) ).getHtml(  );
        }
        AdminUser user = getUser(  );

        HtmlTemplate template = getModifyTemplate( portlet );
        // Format the specific modify form (composed of the article)
        template.substitute( COMBO_DOCUMENT_TYPE_LIST, getDocumentTypesList( strPortletId ) );
        template.substitute( COMBO_DOCUMENT_CATEGORY_LIST, getCategoryList( strPortletId, user ) );
        template.substitute( COMBO_DOCUMENT_LIST, getDocumentList( nPortletId, user ) );

        return template.getHtml(  );
    }

    /**
     * Process portlet's creation
     *
     * @param request The Http request
     * @return The Jsp management URL of the process result
     */
    public String doCreate( HttpServletRequest request )
    {
        DocumentPortlet portlet = new DocumentPortlet(  );
        String strIdPage = request.getParameter( PARAMETER_PAGE_ID );
        int nIdPage = IntegerUtils.convert( strIdPage );

        //gets the identifier of the parent page
        String strDocumentTypeCode = request.getParameter( PARAMETER_DOCUMENT_TYPE_CODE );
        int[] arrayIdCategories = setIdCategory( request );
        Document document = getSelectedDocument( request );

        if ( ( document != null ) && !_selectionService.isPublishable( document, strDocumentTypeCode, arrayIdCategories ) )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_ERROR_DOCUMENT_NOT_PUBLISHABLE,
                AdminMessage.TYPE_STOP );
        }

        // get portlet common attributes
        String strErrorUrl = setPortletCommonData( request, portlet );

        if ( strErrorUrl != null )
        {
            return strErrorUrl;
        }

        portlet.setPageId( nIdPage );

        //gets the specific parameters
        portlet.setDocumentTypeCode( strDocumentTypeCode );

        //Categories
        portlet.setIdCategory( arrayIdCategories );

        //Portlet creation
        _documentPortletHome.create( portlet );

        if ( document != null )
        {
            _selectionService.showOnly( document.getId(  ), portlet.getId(  ) );
        }

        //Displays the page with the new Portlet
        return getPageUrl( nIdPage );
    }

    /**
     * Process portlet's modification
     *
     * @param request The http request
     * @return Management's Url
     */
    public String doModify( HttpServletRequest request )
    {
        // recovers portlet attributes
        String strPortletId = request.getParameter( PARAMETER_PORTLET_ID );
        String strDocumentTypeCode = request.getParameter( PARAMETER_DOCUMENT_TYPE_CODE );
        int nPortletId = IntegerUtils.convert( strPortletId );
        DocumentPortlet portlet = (DocumentPortlet) _documentPortletHome.findByPrimaryKey( nPortletId );
        int[] arrayIdCategories = setIdCategory( request );
        int[] arrayOldIdCategories = portlet.getIdCategory(  );
        Document document = getSelectedDocument( request );

        if ( ( document != null ) && !_selectionService.isPublishable( document, strDocumentTypeCode, arrayIdCategories ) )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_ERROR_DOCUMENT_NOT_PUBLISHABLE,
                AdminMessage.TYPE_STOP );
        }

        if ( arrayIdCategories != null )
        {
            Arrays.sort( arrayIdCategories );
        }

        if ( arrayOldIdCategories != null )
        {
            Arrays.sort( arrayOldIdCategories );
        }

        // A selected document replaces the assigned ones, it is checked against the new type and categories above
        if ( ( document == null ) && ( !Arrays.equals( arrayIdCategories, arrayOldIdCategories ) ||
                !portlet.getDocumentTypeCode(  ).equals( strDocumentTypeCode ) ) &&
                ( _publishingService.getAssignedDocumentsByPortletId( nPortletId ).size(  ) != 0 ) )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_ERROR_DOCUMENTS_MUST_BE_UNASSIGNED,
                AdminMessage.TYPE_STOP );
        }

        // retrieve portlet common attributes
        String strErrorUrl = setPortletCommonData( request, portlet );

        if ( strErrorUrl != null )
        {
            return strErrorUrl;
        }

        portlet.setDocumentTypeCode( strDocumentTypeCode );

        //Categories
        portlet.setIdCategory( arrayIdCategories );

        // updates the portlet
        portlet.update(  );

        if ( document != null )
        {
            _selectionService.showOnly( document.getId(  ), nPortletId );
        }

        // displays the page withe the potlet updated
        return getPageUrl( portlet.getPageId(  ) );
    }

    /**
     * Returns the document selected in the portlet form
     * @param request The http servlet request
     * @return The document, or null if none is selected or the user may not see it
     */
    private Document getSelectedDocument( HttpServletRequest request )
    {
        List<Document> listDocuments = _selectionService.getSelectedDocuments( request, getUser(  ) );

        return listDocuments.isEmpty(  ) ? null : listDocuments.get( 0 );
    }

    /**
     * Set the array of id categories
     * @param request The http servlet request
     * @return The array of id categories
     */
    private int[] setIdCategory( HttpServletRequest request )
    {
        String[] strArrayIdCategory = request.getParameterValues( PARAMETER_CATEGORY );

        if ( strArrayIdCategory != null )
        {
            int[] nArrayIdCategory = new int[strArrayIdCategory.length];
            int i = 0;

            for ( String strIdCategory : strArrayIdCategory )
            {
                nArrayIdCategory[i++] = IntegerUtils.convert( strIdCategory );
            }

            return nArrayIdCategory;
        }

        return new int[0];
    }

    /**
     * Returns an html template containing the document selector
     * @param nPortletId The portlet identifier, 0 for a new portlet
     * @param user The current user
     * @return The html code
     */
    private String getDocumentList( int nPortletId, AdminUser user )
    {
        List<Document> listSelected = new ArrayList<>(  );

        if ( nPortletId > 0 )
        {
            Document documentShown = _publishingService.getFirstValidPublishedDocument( nPortletId );

            if ( ( documentShown != null ) &&
                    _selectionService.getShownDocuments( nPortletId, user ).stream(  )
                                         .anyMatch( d -> d.getId(  ) == documentShown.getId(  ) ) )
            {
                listSelected.add( documentShown );
            }
        }

        return _selectionService.getDocumentSelect( listSelected, false, getLocale(  ) );
    }

    /**
     * Returns a page of the documents that can be chosen in the forms of the document portlets and the document list portlets
     * @param request The http request, with the document type of the portlet, an optional title fragment and the page number
     * @return The page of documents, as JSON
     */
    public String getSearchDocuments( HttpServletRequest request )
    {
        String strPage = request.getParameter( PARAMETER_SEARCH_PAGE );
        int nPage = IntegerUtils.isNumeric( strPage ) ? IntegerUtils.convert( strPage ) : 1;

        return _selectionService.toSearchJson( _selectionService.searchDocuments( getUser(  ),
                request.getParameter( PARAMETER_DOCUMENT_TYPE_CODE ), request.getParameter( PARAMETER_SEARCH_QUERY ), nPage ),
            getLocale(  ) );
    }

    /**
     * Returns an html template containing the list of the portlet types
     * @param strPortletId The Portet Identifier
     * @return The html code
     */
    private String getDocumentTypesList( String strPortletId )
    {
        String strCodeTypeDocument = StringUtils.EMPTY;

        if ( IntegerUtils.isNumeric( strPortletId ) )
        {
            DocumentPortlet portlet = (DocumentPortlet) PortletHome.findByPrimaryKey( IntegerUtils.convert( 
                        strPortletId ) );

            if ( portlet != null )
            {
                strCodeTypeDocument = portlet.getDocumentTypeCode(  );
            }
        }

        _model.put( MARK_CODE_TYPE_DOCUMENT, strCodeTypeDocument );
        _model.put( MARK_DOCUMENT_TYPE_LIST, DocumentTypeHome.getDocumentTypesList(  ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_DOCUMENT_TYPE_LIST, getLocale(  ), _model );

        return template.getHtml(  );
    }

    /**
     * Returns an html template containing the list of the categories
     * @param strPortletId The Portet Identifier
     * @param user The current user
     * @return The html code
     */
    private String getCategoryList( String strPortletId, AdminUser user )
    {
        Collection<CategoryDisplay> listCategoriesDisplay = new ArrayList<CategoryDisplay>(  );

        if ( IntegerUtils.isNumeric( strPortletId ) )
        {
            DocumentPortlet portlet = (DocumentPortlet) PortletHome.findByPrimaryKey( IntegerUtils.convert( 
                        strPortletId ) );

            if ( portlet != null )
            {
                listCategoriesDisplay = _categoryService.getAllCategoriesDisplay( portlet.getIdCategory(  ), user );
            }
        }
        else
        {
            listCategoriesDisplay = _categoryService.getAllCategoriesDisplay( user );
        }


        _model.put( MARK_CATEGORY_LIST, listCategoriesDisplay );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CATEGORY_DOCUMENT_LIST, getLocale(  ), _model );

        return template.getHtml(  );
    }
}
