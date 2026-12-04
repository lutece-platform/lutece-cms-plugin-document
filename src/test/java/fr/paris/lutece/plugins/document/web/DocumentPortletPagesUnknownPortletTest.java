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
package fr.paris.lutece.plugins.document.web;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.document.business.portlet.DocumentListPortlet;
import fr.paris.lutece.plugins.document.business.portlet.DocumentListPortletHome;
import fr.paris.lutece.plugins.document.business.portlet.DocumentPortlet;
import fr.paris.lutece.plugins.document.business.portlet.DocumentPortletHome;
import fr.paris.lutece.plugins.document.web.portlet.DocumentListPortletJspBean;
import fr.paris.lutece.plugins.document.web.portlet.DocumentPortletJspBean;
import fr.paris.lutece.portal.business.portlet.Portlet;
import fr.paris.lutece.portal.business.right.Right;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.business.user.AdminUserHome;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.portal.PortalService;
import fr.paris.lutece.portal.web.admin.AdminFeaturesPageJspBean;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.inject.Inject;

/**
 * The modification form of a document portlet answers the not found page, instead of failing, when the portlet is missing,
 * unknown or of the other document portlet type
 */
public class DocumentPortletPagesUnknownPortletTest extends LuteceTestCase
{
    private static final String ATTRIBUTE_ADMIN_USER = "lutece_admin_user";
    private static final String RIGHT = "CORE_ADMIN_SITE";
    private static final String PARAMETER_PORTLET_ID = "portlet_id";
    private static final String UNKNOWN_ID = "987654";
    /** The back link of the not found page */
    private static final String NOT_FOUND_BACK_URL = "jsp/admin/plugins/document/ManageDocuments.jsp";

    @Inject
    private DocumentPortletJspBean _documentPortletJspBean;
    @Inject
    private DocumentListPortletJspBean _documentListPortletJspBean;
    @Inject
    private DocumentPortletHome _documentPortletHome;
    @Inject
    private DocumentListPortletHome _documentListPortletHome;

    private DocumentPortlet _documentPortlet;
    private DocumentListPortlet _documentListPortlet;

    @BeforeEach
    protected void createPortlets( )
    {
        _documentPortlet = new DocumentPortlet( );
        initPortlet( _documentPortlet );
        _documentPortlet.setDocumentTypeCode( "article" );
        _documentPortletHome.create( _documentPortlet );

        _documentListPortlet = new DocumentListPortlet( );
        initPortlet( _documentListPortlet );
        _documentListPortlet.setDocumentTypeCode( "article" );
        _documentListPortletHome.create( _documentListPortlet );
    }

    @AfterEach
    protected void removePortlets( )
    {
        _documentPortletHome.remove( _documentPortlet );
        _documentListPortletHome.remove( _documentListPortlet );
    }

    private static void initPortlet( Portlet portlet )
    {
        portlet.setPageId( PortalService.getRootPageId( ) );
        portlet.setStyleId( 0 );
        portlet.setColumn( 1 );
        portlet.setOrder( 1 );
        portlet.setName( "junit unknown portlet" );
        portlet.setStatus( Portlet.STATUS_UNPUBLISHED );
        portlet.setDisplayPortletTitle( 0 );
    }

    private MockHttpServletRequest newAdminRequest( AdminFeaturesPageJspBean bean ) throws AccessDeniedException
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        AdminUser user = AdminUserHome.findUserByLogin( "admin" );
        user.setRoles( AdminUserHome.getRolesListForUser( user.getUserId( ) ) );
        Map<String, Right> mapRights = new HashMap<>( );
        Right right = new Right( );
        right.setId( RIGHT );
        mapRights.put( RIGHT, right );
        user.setRights( mapRights );
        user.setLocale( Locale.FRANCE );
        request.getSession( true ).setAttribute( ATTRIBUTE_ADMIN_USER, user );
        bean.init( request, RIGHT );

        return request;
    }

    private static void assertNotFound( String strResult )
    {
        assertTrue( strResult.contains( NOT_FOUND_BACK_URL ), "The not found page is expected, got : " + strResult );
    }

    @Test
    public void testDocumentPortletGetModify( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = newAdminRequest( _documentPortletJspBean );
        assertNotFound( _documentPortletJspBean.getModify( request ) );
        request.setParameter( PARAMETER_PORTLET_ID, UNKNOWN_ID );
        assertNotFound( _documentPortletJspBean.getModify( request ) );
        // a document list portlet is not a document portlet: the cast failed with a ClassCastException
        request.setParameter( PARAMETER_PORTLET_ID, Integer.toString( _documentListPortlet.getId( ) ) );
        assertNotFound( _documentPortletJspBean.getModify( request ) );
    }

    @Test
    public void testDocumentListPortletGetModify( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = newAdminRequest( _documentListPortletJspBean );
        assertNotFound( _documentListPortletJspBean.getModify( request ) );
        request.setParameter( PARAMETER_PORTLET_ID, UNKNOWN_ID );
        assertNotFound( _documentListPortletJspBean.getModify( request ) );
        // a document portlet is not a document list portlet: the cast failed with a ClassCastException
        request.setParameter( PARAMETER_PORTLET_ID, Integer.toString( _documentPortlet.getId( ) ) );
        assertNotFound( _documentListPortletJspBean.getModify( request ) );
    }
}
