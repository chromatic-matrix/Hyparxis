package local.hermeticcodex.contracts

/** No query is 'grounded' without citation locators and checked authority level. */
data class CitedKnowledge(val claimId: String, val content: String, val citations: List<CitationRef>, val evidenceClass: String)
interface KnowledgeRetrieval {
    suspend fun search(query: String, sourceFilter: Set<String>, maxResults: Int = 20): List<CitedKnowledge>
    suspend fun sourceClaim(claimId: String): CitedKnowledge?
}
interface AstronomicalChartEngine {
    suspend fun calculateNatalChart(profile: CalculationProfile, utcInstant: String, latitude: Double, longitude: Double): ChartId
}
