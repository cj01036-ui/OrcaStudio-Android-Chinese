package app.orcaandroid.core

import org.junit.Assert.assertEquals
import org.junit.Test

class BambuAccountRegionTest {

    @Test fun missingUnknownAndRetiredValuesFallBackToGlobal() {
        assertEquals(BambuAccountRegion.GLOBAL, BambuAccountRegion.fromStored(null))
        assertEquals(BambuAccountRegion.GLOBAL, BambuAccountRegion.fromStored(""))
        assertEquals(BambuAccountRegion.GLOBAL, BambuAccountRegion.fromStored("retired"))
    }

    @Test fun storedNamesAndCountryCodesMatchObnRouting() {
        assertEquals(BambuAccountRegion.GLOBAL, BambuAccountRegion.fromStored("GLOBAL"))
        assertEquals(BambuAccountRegion.CN, BambuAccountRegion.fromStored("CN"))
        assertEquals("US", BambuAccountRegion.GLOBAL.countryCode)
        assertEquals("CN", BambuAccountRegion.CN.countryCode)
    }
}
