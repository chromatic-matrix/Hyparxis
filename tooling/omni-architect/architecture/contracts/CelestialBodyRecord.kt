package local.hermeticcodex.contracts

/** Portable design contract; adapt to actual Android project namespaces only after repository audit.
 *  This is NOT a compiled app module or a substitute for ephemeris computation. */
@JvmInline value class ChartId(val value: String)
@JvmInline value class SourceId(val value: String)

data class CalculationProfile(
    val zodiac: String,
    val houseSystem: String,
    val originFrame: String, // geocentric vs topocentric vs heliocentric
    val ephemerisId: String?,
    val nodeDefinition: String?,
    val lilithDefinition: String?,
    val starEpoch: String?,
    val localZoneId: String
)

data class CelestialBodyRecord(
    val id: String,
    val name: String,
    val longitudeDegrees: Double,
    val latitudeDegrees: Double?,
    val declinationDegrees: Double?,
    val speedDegreesPerDay: Double?,
    val chartId: ChartId,
    val sourceId: SourceId,
    val physicalSourcePage: Int,
    val calculationProfile: CalculationProfile
) {
    init { require(longitudeDegrees >= 0.0 && longitudeDegrees < 360.0 && longitudeDegrees.isFinite()) }
}
