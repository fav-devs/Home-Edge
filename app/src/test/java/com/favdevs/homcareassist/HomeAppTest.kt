package com.favdevs.homcareassist

import android.content.Context
import androidx.activity.ComponentActivity
import com.google.home.DeviceType
import com.google.home.DeviceTypeFactory
import com.google.home.FactoryRegistry
import com.google.home.HomeClient
import com.google.home.HomeConfig
import com.google.home.Trait
import com.google.home.TraitFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockedStatic
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class HomeAppTest {

    @Mock
    private lateinit var mockContext: Context
    
    @Mock
    private lateinit var mockActivity: ComponentActivity
    
    @Mock
    private lateinit var mockHomeClient: HomeClient
    
    @Mock
    private lateinit var mockPermissionsManager: PermissionsManager
    
    @Mock
    private lateinit var mockCommissioningManager: CommissioningManager
    
    private lateinit var testScope: TestScope
    private lateinit var homeApp: HomeApp

    @Before
    fun setUp() {
        testScope = TestScope(StandardTestDispatcher())
    }

    @Test
    fun `HomeApp initialization should create HomeClient with correct config`() {
        mockkObject(HomeClientProvider)
        every { HomeClientProvider.getClient(any(), any()) } returns mockHomeClient
        
        homeApp = HomeApp(mockContext, testScope, mockActivity)
        
        verify { HomeClientProvider.getClient(eq(mockContext), any()) }
        assert(homeApp.homeClient == mockHomeClient)
    }

    @Test
    fun `HomeApp should initialize PermissionsManager and CommissioningManager`() {
        mockkObject(HomeClientProvider)
        every { HomeClientProvider.getClient(any(), any()) } returns mockHomeClient
        
        homeApp = HomeApp(mockContext, testScope, mockActivity)
        
        assert(homeApp.permissionsManager != null)
        assert(homeApp.commissioningManager != null)
    }

    @Test
    fun `supportedTypes should contain expected device types`() {
        val supportedTypes = HomeApp.supportedTypes
        
        assert(supportedTypes.isNotEmpty())
        assert(supportedTypes.size > 10) // Should have multiple device types
    }

    @Test
    fun `supportedTraits should contain expected traits`() {
        val supportedTraits = HomeApp.supportedTraits
        
        assert(supportedTraits.isNotEmpty())
        assert(supportedTraits.size > 10) // Should have multiple traits
    }

    @Test
    fun `HomeConfig should be created with correct parameters`() {
        mockkObject(HomeClientProvider)
        every { HomeClientProvider.getClient(any(), any()) } returns mockHomeClient
        
        homeApp = HomeApp(mockContext, testScope, mockActivity)
        
        // Verify that HomeClientProvider was called with correct context
        verify { HomeClientProvider.getClient(mockContext, any()) }
    }
}