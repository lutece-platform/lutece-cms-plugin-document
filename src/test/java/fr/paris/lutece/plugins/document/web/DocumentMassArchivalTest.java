package fr.paris.lutece.plugins.document.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.document.business.Document;
import fr.paris.lutece.plugins.document.business.DocumentHome;
import fr.paris.lutece.plugins.document.business.DocumentMassAction;
import fr.paris.lutece.plugins.document.business.DocumentType;
import fr.paris.lutece.plugins.document.business.publication.DocumentPublication;
import fr.paris.lutece.plugins.document.business.publication.DocumentPublicationHome;
import fr.paris.lutece.plugins.document.business.spaces.DocumentSpace;
import fr.paris.lutece.plugins.document.business.workflow.DocumentState;
import fr.paris.lutece.portal.business.rbac.RBAC;
import fr.paris.lutece.portal.business.rbac.RBACHome;
import fr.paris.lutece.portal.business.rbac.RBACRole;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;

/**
 * Tests the archiving of the documents found by the mass archival search, once confirmed
 */
public class DocumentMassArchivalTest extends LuteceTestCase
{
    private static final String ATTRIBUTE_TO_ARCHIVE = "to_archive";
    private static final String TITLE = "DocumentMassArchivalTest";
    private static final String TITLE_MODIFIED = "DocumentMassArchivalTest modified";
    private static final String ROLE_ALL = "junit_mass_all";
    private static final String ROLE_NO_MASS_ACTION = "junit_mass_no_mass_action";
    private static final String ROLE_NO_DOCUMENT_ACTION = "junit_mass_no_document_action";
    private static final int SPACE_ID = 1;
    private static final int PORTLET_ID = 987654;

    @Inject
    private DocumentJspBean _bean;

    private final List<RBAC> _listRbac = new ArrayList<>( );
    private RBAC _rbacArchive;
    private Document _document;

    @BeforeEach
    public void createData( )
    {
        _document = new Document( );
        _document.setCodeDocumentType( "article" );
        _document.setTitle( TITLE );
        _document.setSpaceId( SPACE_ID );
        _document.setStateId( DocumentState.STATE_VALIDATE );
        _document.setDateCreation( new Timestamp( System.currentTimeMillis( ) ) );
        _document.setDateModification( new Timestamp( System.currentTimeMillis( ) ) );
        _document.setCategories( new ArrayList<>( ) );
        _document.setAttributes( new ArrayList<>( ) );
        DocumentHome.create( _document );

        for ( String strRole : List.of( ROLE_ALL, ROLE_NO_MASS_ACTION, ROLE_NO_DOCUMENT_ACTION ) )
        {
            grant( strRole, DocumentSpace.RESOURCE_TYPE, "VIEW" );
            grant( strRole, DocumentType.RESOURCE_TYPE, "VIEW" );
        }
        _rbacArchive = grant( ROLE_ALL, DocumentType.RESOURCE_TYPE, "ARCHIVE" );
        grant( ROLE_ALL, DocumentMassAction.RESOURCE_TYPE, "MASS_ARCHIVE" );
        grant( ROLE_NO_MASS_ACTION, DocumentType.RESOURCE_TYPE, "ARCHIVE" );
        grant( ROLE_NO_DOCUMENT_ACTION, DocumentMassAction.RESOURCE_TYPE, "MASS_ARCHIVE" );
    }

    @AfterEach
    public void removeData( )
    {
        _listRbac.forEach( rbac -> RBACHome.remove( rbac.getRBACId( ) ) );
        DocumentHome.remove( _document.getId( ) );
    }

    @Test
    public void testDocumentsAreArchived( ) throws Exception
    {
        confirm( ROLE_ALL );

        assertEquals( DocumentState.STATE_ARCHIVED, getState( ) );
    }

    @Test
    public void testNeedsTheMassArchivalPermission( ) throws Exception
    {
        confirm( ROLE_NO_MASS_ACTION );

        assertEquals( DocumentState.STATE_VALIDATE, getState( ) );
    }

    @Test
    public void testNeedsThePermissionOnTheDocument( ) throws Exception
    {
        confirm( ROLE_NO_DOCUMENT_ACTION );

        assertEquals( DocumentState.STATE_VALIDATE, getState( ) );
    }

    @Test
    public void testPermissionRemovedSinceTheSearch( ) throws Exception
    {
        RBACHome.remove( _rbacArchive.getRBACId( ) );
        _listRbac.remove( _rbacArchive );

        confirm( ROLE_ALL );

        assertEquals( DocumentState.STATE_VALIDATE, getState( ) );
    }

    /**
     * A document modified since the search is archived as it is now
     */
    @Test
    public void testDocumentModifiedSinceTheSearch( ) throws Exception
    {
        Document modified = DocumentHome.findByPrimaryKeyWithoutBinaries( _document.getId( ) );
        modified.setTitle( TITLE_MODIFIED );
        DocumentHome.update( modified, false );

        confirm( ROLE_ALL );

        assertEquals( DocumentState.STATE_ARCHIVED, getState( ) );
        assertEquals( TITLE_MODIFIED, DocumentHome.findByPrimaryKeyWithoutBinaries( _document.getId( ) ).getTitle( ) );
    }

    /**
     * The search only finds the documents that are not assigned to a portlet
     */
    @Test
    public void testDocumentPublishedSinceTheSearch( ) throws Exception
    {
        DocumentPublication publication = new DocumentPublication( );
        publication.setPortletId( PORTLET_ID );
        publication.setDocumentId( _document.getId( ) );
        publication.setDocumentOrder( 1 );
        publication.setStatus( DocumentPublication.STATUS_PUBLISHED );
        publication.setDatePublishing( new Timestamp( System.currentTimeMillis( ) ) );
        DocumentPublicationHome.create( publication );

        try
        {
            confirm( ROLE_ALL );

            assertEquals( DocumentState.STATE_VALIDATE, getState( ) );
            assertEquals( 1, DocumentPublicationHome.findByDocumentId( _document.getId( ) ).size( ) );
        }
        finally
        {
            DocumentPublicationHome.removeFromDocumentId( _document.getId( ) );
        }
    }

    @Test
    public void testDocumentMovedSinceTheSearch( ) throws Exception
    {
        // the copy of the search has the former space, the database has the present one
        _document.setSpaceId( SPACE_ID + 1 );

        confirm( ROLE_ALL );

        assertEquals( DocumentState.STATE_VALIDATE, getState( ) );
    }

    private RBAC grant( String strRole, String strResourceType, String strPermission )
    {
        RBAC rbac = new RBAC( );
        rbac.setRoleKey( strRole );
        rbac.setResourceTypeKey( strResourceType );
        rbac.setResourceId( RBAC.WILDCARD_RESOURCES_ID );
        rbac.setPermissionKey( strPermission );
        RBAC created = RBACHome.create( rbac );
        _listRbac.add( created );
        return created;
    }

    private int getState( )
    {
        return DocumentHome.findByPrimaryKeyWithoutBinaries( _document.getId( ) ).getStateId( );
    }

    /**
     * Confirms the archiving of the document found by the search, which is in the session
     */
    private void confirm( String strRole ) throws Exception
    {
        AdminUser user = new AdminUser( );
        user.setUserLevel( 1 );
        user.setLocale( Locale.FRENCH );
        Map<String, RBACRole> mapRoles = new HashMap<>( );
        mapRoles.put( strRole, new RBACRole( strRole, strRole ) );
        user.setRoles( mapRoles );

        MockHttpServletRequest request = new MockHttpServletRequest( );
        AdminUserUtils.registerAdminUserWithRight( request, user, DocumentJspBean.RIGHT_DOCUMENT_MANAGEMENT );
        _bean.init( request, DocumentJspBean.RIGHT_DOCUMENT_MANAGEMENT );
        List<Document> listDocuments = new ArrayList<>( );
        listDocuments.add( _document );
        request.getSession( true ).setAttribute( ATTRIBUTE_TO_ARCHIVE, listDocuments );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _bean.getSecurityTokenService( ).getToken( request, DocumentJspBean.SECURITY_TOKEN_ACTION ) );

        _bean.doMassArchivalDocument( request );

        assertNull( request.getSession( true ).getAttribute( ATTRIBUTE_TO_ARCHIVE ) );
    }
}
