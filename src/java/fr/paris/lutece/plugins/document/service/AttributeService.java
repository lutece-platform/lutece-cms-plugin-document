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
package fr.paris.lutece.plugins.document.service;

import fr.paris.lutece.plugins.document.business.attributes.AttributeTypeHome;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.util.ReferenceItem;
import fr.paris.lutece.util.ReferenceList;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Named;
import jakarta.servlet.ServletContext;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;


/**
 * Attribute Service.
 * <p>
 * The attribute managers are read from the database on the first call to {@link #getManager(String)}, not when the bean is created: the bean is
 * created at startup, and a database that is not reachable yet must not fail the deployment.
 * </p>
 */
@ApplicationScoped
@Named( "document.AttributeService" )
public class AttributeService
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private final Object _lock = new Object( );

    /** The managers by attribute type code, null until they are loaded */
    private volatile Map<String, AttributeManager> _mapManagers;

    /** Creates a new instance of AttributeService */
    public AttributeService(  )
    {
    }

    /**
     * Returns the manager of an attribute
     * @param strAttributeType The attribute type code
     * @return An manager object
     */
    public AttributeManager getManager( String strAttributeType )
    {
        return getManagers( ).get( strAttributeType );
    }

    /**
     * Returns the managers, loading them on the first call. A failed load is not cached: the next call tries again.
     * @return The managers by attribute type code
     */
    private Map<String, AttributeManager> getManagers( )
    {
        Map<String, AttributeManager> mapManagers = _mapManagers;

        if ( mapManagers == null )
        {
            synchronized ( _lock )
            {
                mapManagers = _mapManagers;

                if ( mapManagers == null )
                {
                    mapManagers = loadManagers( );
                    _mapManagers = mapManagers;
                }
            }
        }

        return mapManagers;
    }

    /**
     * Instantiates the managers declared in the database
     * @return The managers by attribute type code
     */
    private Map<String, AttributeManager> loadManagers( )
    {
        Map<String, AttributeManager> mapManagers = new HashMap<>( );

        for ( ReferenceItem item : findAttributeManagersList( ) )
        {
            String strManagerKey = item.getCode(  );
            String strManagerClass = item.getName(  );

            try
            {
                AttributeManager manager = (AttributeManager) Class.forName( strManagerClass ).getDeclaredConstructor(  ).newInstance(  );
                manager.setAttributeTypeCode( item.getCode(  ) );
                mapManagers.put( strManagerKey, manager );
            }
            catch ( ReflectiveOperationException e )
            {
                LOGGER.error( "The manager {} of the attribute type {} cannot be created", strManagerClass, item.getCode( ), e );
            }
        }

        return Collections.unmodifiableMap( mapManagers );
    }

    /**
     * Reads the list of the attribute managers (code, class name) from the database
     * @return The list of the attribute managers
     */
    protected ReferenceList findAttributeManagersList( )
    {
        return AttributeTypeHome.getAttributeManagersList(  );
    }

	/**
     * This method observes the initialization of the {@link ApplicationScoped} context.
     * It ensures that this CDI beans are instantiated at the application startup.
     *
     * <p>This method is triggered automatically by CDI when the {@link ApplicationScoped} context is initialized,
     * which typically occurs during the startup of the application server.</p>
     *
     * @param context the {@link ServletContext} that is initialized. This parameter is observed
     *                and injected automatically by CDI when the {@link ApplicationScoped} context is initialized.
     */
    public void initializedService( @Observes @Initialized( ApplicationScoped.class ) ServletContext context ) 
    {
        // This method is intentionally left empty to trigger CDI bean instantiation.
        // It reads nothing from the database: the managers are loaded on first use.
    }
}
