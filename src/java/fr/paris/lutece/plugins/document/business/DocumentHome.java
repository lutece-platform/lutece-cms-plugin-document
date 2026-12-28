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
package fr.paris.lutece.plugins.document.business;

import fr.paris.lutece.plugins.document.service.docsearch.DocSearchService;
import fr.paris.lutece.portal.service.database.AppConnectionService;
import fr.paris.lutece.portal.service.database.PluginConnectionService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.resource.ExtendableResourceRemovalListenerService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import jakarta.enterprise.inject.spi.CDI;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * This class provides instances management methods (create, find, ...) for Document objects
 */
public final class DocumentHome
{
    private static final Logger LOGGER = LogManager.getLogger( );
    // Static variable pointed at the DAO instance
    private static IDocumentDAO _dao =  CDI.current( ).select( IDocumentDAO.class ).get( );

    private static DocSearchService _docSearchService = CDI.current( ).select( DocSearchService.class ).get( );
    
    
    /**
     * Private constructor - this class need not be instantiated
     */
    private DocumentHome( )
    {
    }

    /**
     * Creation of an instance of document
     *
     * @param document
     *            The instance of the document which contains the informations to store
     * @return The instance of document which has been created with its primary key.
     */
    public static Document create( Document document )
    {
        _dao.insert( document );
        _docSearchService.addIndexerAction( document.getId( ), IndexerAction.TASK_CREATE );

        /*
         * IndexationService.addIndexerAction( document.getId(), DocumentIndexer.INDEXER_NAME, IndexerAction.TASK_CREATE );
         */
        return document;
    }

    /**
     * Update of the document which is specified in parameter
     *
     * @return The instance of the document which has been updated
     * @param bUpdateContent
     *            True to update content, false otherwise
     * @param document
     *            The instance of the document which contains the data to store
     */
    public static Document update( Document document, boolean bUpdateContent )
    {
        _dao.store( document, bUpdateContent );
        _docSearchService.addIndexerAction( document.getId( ), IndexerAction.TASK_MODIFY );

        /*
         * if(PublishingService.getInstance().isPublished(document.getId())) { IndexationService.getInstance().addIndexerAction( document.getId() ,
         * DocumentIndexer.INDEXER_NAME , IndexerAction.TASK_MODIFY , IndexationService.ALL_DOCUMENT ); }
         */
        return document;
    }

    /**
     * Validate of the document attributes
     * 
     * @param nIdDocument
     *            The id of the document
     */
    public static void validateAttributes( int nIdDocument )
    {
        _dao.validateAttributes( nIdDocument );
    }

    /**
     * Remove the Document whose identifier is specified in parameter
     *
     * @param nDocumentId
     *            The id of the document to remove
     */
    public static void remove( int nDocumentId )
    {
        _dao.delete( nDocumentId );
        _docSearchService.addIndexerAction( nDocumentId, IndexerAction.TASK_DELETE );
        // We remove extensions of the removed document if any
        ExtendableResourceRemovalListenerService.doRemoveResourceExtentions( Document.PROPERTY_RESOURCE_TYPE, Integer.toString( nDocumentId ) );
    }

    ///////////////////////////////////////////////////////////////////////////
    // Finders

    /**
     * Returns an instance of a document whose identifier is specified in parameter
     *
     * @param nKey
     *            The Primary key of the document
     * @return An instance of document
     */
    public static Document findByPrimaryKey( int nKey )
    {
        return _dao.load( nKey );
    }

    /**
     * Returns an instance of a document whose identifier is specified in parameter
     *
     * @param nKey
     *            The Primary key of the document
     * @return An instance of document
     */
    public static Document findByPrimaryKeyWithoutBinaries( int nKey )
    {
        return _dao.loadWithoutBinaries( nKey );
    }

    /**
     * Returns documents by space id
     * 
     * @param nSpaceId
     *            The space Id
     * @return A list of documents
     */
    public static List<Document> findBySpaceKey( int nSpaceId )
    {
        return _dao.loadFromSpaceId( nSpaceId );
    }

    /**
     * Returns a collection of documents ids
     * 
     * @return A collection of documents ids
     * @param filter
     *            The filter
     * @param locale
     *            The locale
     */
    public static Collection<Integer> findPrimaryKeysByFilter( DocumentFilter filter, Locale locale )
    {
        return _dao.selectPrimaryKeysByFilter( filter );
    }

    /**
     * Returns a collection of documents objects
     * 
     * @return A collection of documents
     * @param filter
     *            The filter
     * @param locale
     *            The locale
     */
    public static List<Document> findByFilter( DocumentFilter filter, Locale locale )
    {
        List<Document> listDocuments = _dao.selectByFilter( filter );

        return (List) I18nService.localizeCollection( listDocuments, locale );
    }

    /**
     * Returns a collection of documents objects If more than one category is specified on filter, the result will corresponding to the document wich matched
     * with one category at least.
     * 
     * @param document
     *            The {@link Document}
     * @param locale
     *            The {@link Locale}
     * @return A collection of documents
     */
    public static List<Document> findByRelatedCategories( Document document, Locale locale )
    {
        List<Document> listDocuments = _dao.selectByRelatedCategories( document );

        return (List) I18nService.localizeCollection( listDocuments, locale );
    }

    /**
     * Get the validated resource of an attribute of a document
     * 
     * @param nDocumentId
     *            The id of the document
     * @param nAttributeId
     *            The id of the attribute to get the resource of
     * @return the document resource, of null if none was found
     */
    public static DocumentResource getValidatedResource( int nDocumentId, int nAttributeId )
    {
        return _dao.loadSpecificResource( nDocumentId, nAttributeId, true );
    }

    /**
     * Get the working resource of an attribute of a document
     * 
     * @param nDocumentId
     *            The id of the document
     * @param nAttributeId
     *            the id of the attribute
     * @return the document resource, of null if none was found
     */
    public static DocumentResource getWorkingResource( int nDocumentId, int nAttributeId )
    {
        return _dao.loadSpecificResource( nDocumentId, nAttributeId, false );
    }

    /**
     * Get a document resource
     * 
     * @param nDocumentId
     *            The id of the document
     * @return The document resource
     */
    public static DocumentResource getResource( int nDocumentId )
    {
        return _dao.loadResource( nDocumentId );
    }

    /**
     * Gets all documents id
     * 
     * @return A collection of Integer
     */
    public static Collection<Integer> findAllPrimaryKeys( )
    {
        return _dao.selectAllPrimaryKeys( );
    }

    /**
     * Gets the ids of the documents whose validated content has a text value containing a fragment
     *
     * @param strFragment
     *            The fragment searched in the text values
     * @param nExcludedDocumentId
     *            The id of a document to leave out
     * @return The ids of the documents
     */
    public static Collection<Integer> findIdsByValidatedTextValue( String strFragment, int nExcludedDocumentId )
    {
        return _dao.selectIdsByValidatedTextValue( strFragment, nExcludedDocumentId );
    }

    /**
     * Get the list of every documents
     * 
     * @return The list of every documents

    /**
     * Load document attributes
     * 
     * @param document
     *            the document reference
     */
    public static void loadAttributes( Document document )
    {
        _dao.loadAttributes( document );
    }

    /**
     * Load document attributes
     * 
     * @param document
     *            the document reference
     * @param bValidated
     *            true if the content of the document must be validated, false otherwise
     */
    public static void loadAttributesWithoutBinaries( Document document, boolean bValidated )
    {
        _dao.loadAttributesWithoutBinaries( document, bValidated );
    }

    /**
     * Load document pageTemplatePath
     * 
     * @param idPageTemplateDocument
     *            the Id page template identifier
     * @return the page template document path
     */
    public static String getPageTemplateDocumentPath( int idPageTemplateDocument )
    {
        return _dao.getPageTemplateDocumentPath( idPageTemplateDocument );
    }

    /**
     * Load document type and date last modification for HTTP GET conditional request ("If-Modified-Since")
     * 
     * @param nDocumentId
     *            The document id
     * @return the document
     */
    public static Document loadLastModifiedAttributes( int nDocumentId )
    {
        return _dao.loadLastModifiedAttributes( nDocumentId );
    }

    /**
     * Load the data of last Document the user worked in from the table
     *
     * @param strUserName
     *            the user name
     * @return the instance of the Document
     */
    public static Document loadLastModifiedDocumentFromUser( String strUserName )
    {
        return _dao.loadLastModifiedDocumentFromUser( strUserName );
    }

    /**
     * Load the data of last Document the user worked in from the table
     *
     * @return the instance of the Document
     */
    public static Document loadLastPublishedDocument( )
    {
        return _dao.loadLastPublishedDocument( );
    }

    /**
     * Returns a page of the documents of a type that have a validated version, the last created first. The documents are returned without their
     * attributes nor their categories, with their space name.
     *
     * @param strCodeDocumentType
     *            The document type code
     * @param strTitleFragment
     *            A fragment the working or the validated title contains, ignoring case, or an empty string for any title
     * @param listSpaceIds
     *            The spaces the documents belong to
     * @param nOffset
     *            The number of documents skipped
     * @param nLimit
     *            The maximum number of documents returned
     * @return The list of the documents
     */
    public static List<Document> findWithValidatedVersion( String strCodeDocumentType, String strTitleFragment, Collection<Integer> listSpaceIds,
            int nOffset, int nLimit )
    {
        return _dao.selectWithValidatedVersion( strCodeDocumentType, strTitleFragment, listSpaceIds, nOffset, nLimit );
    }

    /**
     * Counts the documents of a type that have a validated version
     *
     * @param strCodeDocumentType
     *            The document type code
     * @param strTitleFragment
     *            A fragment the working or the validated title contains, ignoring case, or an empty string for any title
     * @param listSpaceIds
     *            The spaces the documents belong to
     * @return The number of documents
     */
    public static int countWithValidatedVersion( String strCodeDocumentType, String strTitleFragment, Collection<Integer> listSpaceIds )
    {
        return _dao.countWithValidatedVersion( strCodeDocumentType, strTitleFragment, listSpaceIds );
    }

    /**
     * Returns the metadata of the documents still stored in the legacy XML column, before the migration to JSON
     *
     * @return The legacy XML metadata by document identifier
     */
    public static Map<Integer, String> findLegacyMetadata( )
    {
        return _dao.selectLegacyMetadata( );
    }

    /**
     * Stores the metadata migrated from the legacy XML column, and clears the legacy column
     *
     * @param nDocumentId
     *            The document identifier
     * @param strMetadata
     *            The metadata, as a JSON object
     */
    public static void storeMigratedMetadata( int nDocumentId, String strMetadata )
    {
        _dao.storeMigratedMetadata( nDocumentId, strMetadata );
    }

    /**
     * Get the max_allowed_packet value from MySQL configuration
     *
     * @return the max_allowed_packet value as a String (e.g., "16777216" or "16M"), or null if unable to retrieve or if the database is not
     *         MySQL / MariaDB (the variable and the SHOW command exist only there)
     */
    public static String getMaxAllowedPacket( )
    {
        if ( !isMySqlDatabase( ) )
        {
            return null;
        }
        String strSQL = "SHOW VARIABLES LIKE 'max_allowed_packet'";
        String strMaxPacket = null;
        
        try ( fr.paris.lutece.util.sql.DAOUtil daoUtil = new fr.paris.lutece.util.sql.DAOUtil( strSQL ) )
        {
            daoUtil.executeQuery( );
            
            if ( daoUtil.next( ) )
            {
                strMaxPacket = daoUtil.getString( 2 ); // Column 2 is the value
            }
        }
        catch ( Exception e )
        {
            LOGGER.error( "Error while retrieving MySQL variable 'max_allowed_packet'", e );
            // Return null if unable to query
            strMaxPacket = null;
        }
        
        return strMaxPacket;
    }

    /**
     * Tells whether the database of the default pool is MySQL or MariaDB
     *
     * @return true for MySQL or MariaDB
     */
    private static boolean isMySqlDatabase( )
    {
        PluginConnectionService connectionService = AppConnectionService.getDefaultConnectionService( );
        Connection connection = null;
        try
        {
            connection = connectionService.getConnection( );
            String strProduct = connection.getMetaData( ).getDatabaseProductName( );
            return strProduct != null && ( strProduct.toLowerCase( Locale.ROOT ).contains( "mysql" ) || strProduct.toLowerCase( Locale.ROOT ).contains( "mariadb" ) );
        }
        catch( SQLException e )
        {
            LOGGER.error( "Unable to read the product name of the database", e );
            return false;
        }
        finally
        {
            if ( connection != null )
            {
                connectionService.freeConnection( connection );
            }
        }
    }
}
