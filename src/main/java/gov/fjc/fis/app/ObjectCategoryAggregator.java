package gov.fjc.fis.app;

import gov.fjc.fis.entity.dto.ActivityProjectionDto;
import gov.fjc.fis.entity.dto.ActivityReimbursementDto;
import gov.fjc.fis.entity.dto.ObjectCategoryDto;
import gov.fjc.fis.entity.dto.ObligationDto;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static gov.fjc.fis.app.FisConstants.OBBBA_DIVISION_CODE;

/**
 * Utility class that aggregates financial activity into an
 * {@link ObjectCategoryDto}.
 *
 * <p>This class provides helper methods used during Budget Request report
 * generation to summarize obligation, projection, and reimbursement data at
 * the object category level. Aggregated values are applied directly to the
 * supplied {@link ObjectCategoryDto}, allowing multiple source records to be
 * rolled into a single category summary.
 *
 * <p>The class supports two types of aggregation:
 * <ul>
 *   <li>Aggregation of financial amounts by reporting period (prior year,
 *       current year, and current two-year values).</li>
 *   <li>Aggregation of current-year activity by funding source, separating
 *       discretionary funding from mandatory funding associated with the
 *       One Big Beautiful Bill Act (OBBBA).</li>
 * </ul>
 *
 * <p>Source data is obtained from obligation, projection, and reimbursement
 * DTOs. Existing values in the target object category are incremented rather
 * than replaced, allowing multiple aggregation operations to contribute to
 * the same summary object.
 *
 * @see ObjectCategoryDto
 * @see ObligationDto
 * @see ActivityProjectionDto
 * @see ActivityReimbursementDto
 *
 * @author Doug Mitchell
 */
public final class ObjectCategoryAggregator {

    /**
     * Identifies obligation records funded through OBBBA.
     */
    private static final Predicate<ObligationDto> IS_OBBBA_OBLIGATION =
            obbba(ObligationDto::getDivisionCode);

    /**
     * Identifies obligation records funded through regular discretionary
     * appropriations.
     */
    private static final Predicate<ObligationDto> IS_DISCRETIONARY_OBLIGATION =
            IS_OBBBA_OBLIGATION.negate();

    /**
     * Identifies projection records funded through OBBBA.
     */
    private static final Predicate<ActivityProjectionDto> IS_OBBBA_PROJECTION =
            obbba(ActivityProjectionDto::getDivisionCode);

    /**
     * Identifies projection records funded through regular discretionary
     * appropriations.
     */
    private static final Predicate<ActivityProjectionDto> IS_DISCRETIONARY_PROJECTION =
            IS_OBBBA_PROJECTION.negate();

    /**
     * Identifies reimbursement records funded through OBBBA.
     */
    private static final Predicate<ActivityReimbursementDto> IS_OBBBA_REIMBURSEMENT =
            obbba(ActivityReimbursementDto::getDivisionCode);

    /**
     * Identifies reimbursement records funded through regular discretionary
     * appropriations.
     */
    private static final Predicate<ActivityReimbursementDto> IS_DISCRETIONARY_REIMBURSEMENT =
            IS_OBBBA_REIMBURSEMENT.negate();

    private ObjectCategoryAggregator() {
    }

    /**
     * Accumulates current one-year financial amounts from the supplied obligation,
     * projection, and reimbursement records into the specified object category.
     *
     * <p>Source records are classified as either discretionary or mandatory
     * (OBBBA-funded) based on their division code. Amounts are summed separately
     * for each funding category and applied to the corresponding fields of the
     * target {@link ObjectCategoryDto}.
     *
     * <p>The following totals are calculated:
     * <ul>
     *   <li>Obligated amounts</li>
     *   <li>Disbursed amounts</li>
     *   <li>Projected amounts</li>
     *   <li>Reimbursed amounts</li>
     * </ul>
     *
     * <p>Obligations contribute both obligated and disbursed values, projections
     * contribute projected values, and reimbursements contribute reimbursed values.
     * Existing values in the target DTO are incremented rather than replaced.
     *
     * @param dto
     *         the object category DTO that receives the calculated discretionary
     *         and mandatory totals
     * @param ob
     *         the obligation records containing obligated and disbursed amounts
     *         to be summarized
     * @param proj
     *         the activity projection records containing projected amounts to be
     *         summarized
     * @param reimb
     *         the activity reimbursement records containing reimbursed amounts to
     *         be summarized
     */
    public static void accumulateFundTypes(
            ObjectCategoryDto dto,
            List<ObligationDto> ob,
            List<ActivityProjectionDto> proj,
            List<ActivityReimbursementDto> reimb) {
        // DISCRETIONARY (regular appropriation)
        dto.addDiscretionaryObligated(
                BigDecimalUtils.sum(ob, IS_DISCRETIONARY_OBLIGATION, ObligationDto::getCurrentOneYearObligated));
        dto.addDiscretionaryDisbursed(
                BigDecimalUtils.sum(ob, IS_DISCRETIONARY_OBLIGATION, ObligationDto::getCurrentOneYearDisbursed));
        dto.addDiscretionaryProjected(
                BigDecimalUtils.sum(proj, IS_DISCRETIONARY_PROJECTION, ActivityProjectionDto::getCurrentOneYearAmount));
        dto.addDiscretionaryReimbursed(
                BigDecimalUtils.sum(reimb, IS_DISCRETIONARY_REIMBURSEMENT, ActivityReimbursementDto::getCurrentOneYearAmount));

        // One Big Beautiful Bill Act (OBBBA)
        dto.addMandatoryObligated(
                BigDecimalUtils.sum(ob, IS_OBBBA_OBLIGATION, ObligationDto::getCurrentOneYearObligated));
        dto.addMandatoryDisbursed(
                BigDecimalUtils.sum(ob, IS_OBBBA_OBLIGATION, ObligationDto::getCurrentOneYearDisbursed));
        dto.addMandatoryProjected(
                BigDecimalUtils.sum(proj, IS_OBBBA_PROJECTION, ActivityProjectionDto::getCurrentOneYearAmount));
        dto.addMandatoryReimbursed(
                BigDecimalUtils.sum(reimb, IS_OBBBA_REIMBURSEMENT, ActivityReimbursementDto::getCurrentOneYearAmount));
    }

    /**
     * Creates a predicate that identifies records associated with OBBBA funding.
     *
     * <p>The returned predicate evaluates the division code extracted from each
     * item and returns {@code true} when it matches
     * {@link FisConstants#OBBBA_DIVISION_CODE}. Items with any other division code,
     * including {@code null}, evaluate to {@code false}.
     *
     * @param divisionCodeGetter
     *         function used to obtain the division code from the target object
     * @param <T>
     *         the DTO type being evaluated
     * @return a predicate that returns {@code true} for OBBBA-funded records
     */
    private static <T> Predicate<T> obbba(Function<? super T, String> divisionCodeGetter) {
        return item -> OBBBA_DIVISION_CODE.equals(divisionCodeGetter.apply(item));
    }

    /**
     * Accumulates financial activity amounts from the supplied obligation,
     * projection, and reimbursement records into the specified object category.
     *
     * <p>The method summarizes values across all supplied records and applies the
     * resulting totals to the target {@link ObjectCategoryDto}. Amounts are
     * accumulated for each reporting period represented by the source data:
     *
     * <ul>
     *   <li>Prior year</li>
     *   <li>Current year</li>
     *   <li>Current two-year</li>
     * </ul>
     *
     * <p>The following categories of activity are aggregated:
     *
     * <ul>
     *   <li>Obligated amounts</li>
     *   <li>Disbursed amounts</li>
     *   <li>Projected amounts</li>
     *   <li>Reimbursed amounts</li>
     * </ul>
     *
     * <p>Existing values in the target DTO are incremented rather than replaced,
     * allowing multiple aggregation operations to contribute to the same object
     * category summary.
     *
     * @param dto
     *         the object category DTO that receives the aggregated totals
     * @param ob
     *         obligation records containing obligated and disbursed amounts
     * @param proj
     *         projection records containing projected amounts
     * @param reimb
     *         reimbursement records containing reimbursed amounts
     */
    public static void accumulateAmounts(
            ObjectCategoryDto dto,
            List<ObligationDto> ob,
            List<ActivityProjectionDto> proj,
            List<ActivityReimbursementDto> reimb) {
        // Obligations
        dto.addPriorYearObligated(BigDecimalUtils.sum(ob, ObligationDto::getPriorTwoYearObligated));
        dto.addPriorYearDisbursed(BigDecimalUtils.sum(ob, ObligationDto::getPriorTwoYearDisbursed));
        dto.addCurrentYearObligated(BigDecimalUtils.sum(ob, ObligationDto::getCurrentOneYearObligated));
        dto.addCurrentYearDisbursed(BigDecimalUtils.sum(ob, ObligationDto::getCurrentOneYearDisbursed));
        dto.addCurrentTwoYearObligated(BigDecimalUtils.sum(ob, ObligationDto::getCurrentTwoYearObligated));
        dto.addCurrentTwoYearDisbursed(BigDecimalUtils.sum(ob, ObligationDto::getCurrentTwoYearDisbursed));

        // Projections
        dto.addPriorYearProjected(BigDecimalUtils.sum(proj, ActivityProjectionDto::getPriorTwoYearAmount));
        dto.addCurrentYearProjected(BigDecimalUtils.sum(proj, ActivityProjectionDto::getCurrentOneYearAmount));
        dto.addCurrentTwoYearProjected(BigDecimalUtils.sum(proj, ActivityProjectionDto::getCurrentTwoYearAmount));

        // Reimbursements
        dto.addPriorYearReimbursed(BigDecimalUtils.sum(reimb, ActivityReimbursementDto::getPriorTwoYearAmount));
        dto.addCurrentYearReimbursed(BigDecimalUtils.sum(reimb, ActivityReimbursementDto::getCurrentOneYearAmount));
        dto.addCurrentTwoYearReimbursed(BigDecimalUtils.sum(reimb, ActivityReimbursementDto::getCurrentTwoYearAmount));
    }
}