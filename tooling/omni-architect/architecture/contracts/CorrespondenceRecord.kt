package local.hermeticcodex.contracts

/** A correspondence is NOT an identity. Provenance is mandatory. */
enum class SymbolicRelation {
    CORRESPONDS_TO, ASSOCIATED_WITH, VARIANT_NAME_OF, IS_A, PART_OF,
    DEPICTS, CLAIMED_BY, DERIVED_FROM, CONTRADICTS, SAME_AS_REVIEWED
}

data class CitationRef(
    val sourceId: String,
    val pdfPhysicalPage: Int?,
    val printedPage: String?,
    val tableId: String?,
    val rowId: String?,
    val columnId: String?
)

data class CorrespondenceRecord(
    val id: String,
    val sourceNodeId: String,
    val targetNodeId: String,
    val relation: SymbolicRelation,
    val traditionId: String,
    val citations: List<CitationRef>,
    val reviewStatus: String
) {
    init { require(sourceNodeId.isNotBlank() && targetNodeId.isNotBlank()); require(citations.isNotEmpty()) }
}
