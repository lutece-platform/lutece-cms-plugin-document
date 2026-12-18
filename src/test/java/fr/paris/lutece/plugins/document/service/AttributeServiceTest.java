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

import fr.paris.lutece.plugins.document.service.attributes.TextManager;
import fr.paris.lutece.portal.service.util.AppException;
import fr.paris.lutece.util.ReferenceList;

import jakarta.enterprise.inject.Vetoed;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The attribute managers are read on first use, not when the bean is created at startup (LUT-36270)
 */
public class AttributeServiceTest
{
    /**
     * Attribute service whose database read is counted, and fails while the database is "down"
     */
    @Vetoed
    private static class CountingAttributeService extends AttributeService
    {
        private final AtomicInteger _nReads = new AtomicInteger( );
        private final AtomicBoolean _bDatabaseDown = new AtomicBoolean( );

        @Override
        protected ReferenceList findAttributeManagersList( )
        {
            _nReads.incrementAndGet( );

            if ( _bDatabaseDown.get( ) )
            {
                throw new AppException( "Database access error" );
            }

            ReferenceList list = new ReferenceList( );
            list.addItem( "text", TextManager.class.getName( ) );
            list.addItem( "unknown", "fr.paris.lutece.plugins.document.service.attributes.NoSuchManager" );

            return list;
        }
    }

    @Test
    public void testCreationAndStartupObserverDoNotReadTheDatabase( )
    {
        CountingAttributeService service = new CountingAttributeService( );
        service._bDatabaseDown.set( true );

        service.initializedService( null );

        assertEquals( 0, service._nReads.get( ) );
    }

    @Test
    public void testManagersAreLoadedOnceOnFirstUse( )
    {
        CountingAttributeService service = new CountingAttributeService( );

        AttributeManager manager = service.getManager( "text" );

        assertInstanceOf( TextManager.class, manager );
        assertEquals( "text", manager.getAttributeTypeCode( ) );
        assertSame( manager, service.getManager( "text" ) );
        assertNull( service.getManager( "unknown" ) );
        assertNull( service.getManager( "missing" ) );
        assertEquals( 1, service._nReads.get( ) );
    }

    @Test
    public void testFailedLoadIsRetriedOnNextUse( )
    {
        CountingAttributeService service = new CountingAttributeService( );
        service._bDatabaseDown.set( true );

        assertThrows( AppException.class, ( ) -> service.getManager( "text" ) );

        service._bDatabaseDown.set( false );

        assertInstanceOf( TextManager.class, service.getManager( "text" ) );
        assertEquals( 2, service._nReads.get( ) );
    }

    @Test
    public void testConcurrentFirstUseLoadsOnce( ) throws Exception
    {
        CountingAttributeService service = new CountingAttributeService( );
        int nThreads = 8;
        ExecutorService executor = Executors.newFixedThreadPool( nThreads );
        CountDownLatch start = new CountDownLatch( 1 );
        List<Future<AttributeManager>> futures = new ArrayList<>( );

        try
        {
            for ( int i = 0; i < nThreads; i++ )
            {
                futures.add( executor.submit( ( ) -> {
                    start.await( );
                    return service.getManager( "text" );
                } ) );
            }

            start.countDown( );

            AttributeManager first = futures.get( 0 ).get( 10, TimeUnit.SECONDS );

            for ( Future<AttributeManager> future : futures )
            {
                assertSame( first, future.get( 10, TimeUnit.SECONDS ) );
            }
        }
        finally
        {
            executor.shutdownNow( );
            assertTrue( executor.awaitTermination( 10, TimeUnit.SECONDS ) );
        }

        assertEquals( 1, service._nReads.get( ) );
    }
}
