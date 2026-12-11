package gov.fjc.fis.service;

import gov.fjc.fis.entity.Appropriation;
import gov.fjc.fis.entity.Division;
import gov.fjc.fis.entity.personnel.*;
import io.jmix.core.DataManager;
import io.jmix.core.FetchPlan;
import io.jmix.core.Sort;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Provides data access and calculation utilities used by personnel
 * projection processes.
 * <p>
 * This service supplies pay periods, appropriations, positions, action
 * codes, and bonus projection data required to perform personnel cost
 * forecasting and staffing projections. It also provides fiscal-year and
 * business-day calculations used to determine projection periods and
 * reporting ranges.
 * </p>
 * <p>
 * The service centralizes personnel projection-related queries and date
 * calculations to promote consistent forecasting logic throughout the
 * application.
 * </p>
 *
 * @author Doug Mitchell
 */
@Component("fis_PersonnelProjectionService")
public class PersonnelProjectionService {
    private final DataManager dataManager;

    public PersonnelProjectionService(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    /**
     * Retrieves pay periods for the calendar years represented by the specified
     * appropriations fiscal years.
     * <p>
     * The fiscal year values are obtained from each appropriation's budget
     * fiscal year. All pay periods whose pay year matches one of the specified
     * fiscal years are returned.
     * </p>
     * <p>
     * Results are ordered by fiscal year in descending order and then by pay
     * period number within each fiscal year.
     * </p>
     *
     * @param appropriations the appropriations whose budget fiscal years are
     *                       used to identify eligible pay periods
     * @return a list of pay periods associated with the fiscal years represented
     * by the specified appropriations
     * @throws NullPointerException if {@code appropriations} is {@code null}
     */
    public List<PayPeriod> getPayPeriods(List<Appropriation> appropriations) {
        Objects.requireNonNull(appropriations, "appropriations must not be null");

        if (appropriations.isEmpty()) {
            return List.of();
        }

        List<Integer> yearList = appropriations.stream()
                .map(Appropriation::getBudgetFiscalYear)
                .map(Integer::valueOf)
                .toList();

        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod e"
                        + " WHERE e.payYear IN :years"
                        + " ORDER BY e.payYear DESC, e.payPeriod")
                .parameter("years", yearList)
                .list();
    }

    /**
     * Retrieves all pay periods beginning with the earliest pay period that has
     * associated position actions.
     * <p>
     * The method first determines the oldest pay period referenced by a position
     * action. It then returns all pay periods whose start date is on or after
     * that pay period's start date.
     * </p>
     * <p>
     * If no pay periods are associated with position actions, the specified
     * current pay period is used as the starting point for the search.
     * </p>
     *
     * @param currentPayPeriod the current pay period used as a fallback when no
     *                         pay periods are associated with position actions
     * @return a list of pay periods beginning with the earliest pay period
     * referenced by a position action
     * @throws NullPointerException if {@code currentPayPeriod} is {@code null}
     */
    public List<PayPeriod> fetchPayPeriodsWithPositionActions(PayPeriod currentPayPeriod) {
        Objects.requireNonNull(
                currentPayPeriod,
                "currentPayPeriod must not be null");

        PayPeriod oldest = dataManager.load(PayPeriod.class)
                .query("SELECT DISTINCT p "
                        + "FROM fis_PositionAction e "
                        + "INNER JOIN fis_PayPeriod p ON p = e.payPeriod "
                        + "ORDER BY p.startDate ASC")
                .maxResults(1)
                .optional()
                .orElse(currentPayPeriod);

        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod e "
                        + "WHERE e.startDate >= :first "
                        + "ORDER BY e.startDate")
                .parameter("first", oldest.getStartDate())
                .list();
    }

    /**
     * Retrieves the pay periods applicable to the specified appropriation and
     * current pay period.
     * <p>
     * The fiscal year is determined from the appropriation's budget fiscal year.
     * Pay periods are included when they overlap the fiscal year beginning on
     * October 1 of the preceding calendar year and ending on September 30 of
     * the budget fiscal year.
     * </p>
     * <p>
     * To limit the result set to relevant periods, only pay periods whose start
     * date is on or after the start date of the pay period immediately preceding
     * the current pay period are returned.
     * </p>
     * <p>
     * Results are returned in ascending order by pay period start date and may
     * include pay periods that begin before or end after the fiscal year
     * boundaries, provided they overlap the fiscal year date range.
     * </p>
     *
     * @param appropriation    the appropriation whose budget fiscal year determines
     *                         the fiscal year date range
     * @param currentPayPeriod the current pay period used to establish the
     *                         earliest eligible pay period
     * @return a chronologically ordered list of pay periods that overlap the
     * appropriation's fiscal year and satisfy the minimum start-date
     * requirement
     * @throws NullPointerException     if {@code appropriation} or
     *                                  {@code currentPayPeriod} is {@code null}
     * @throws IllegalArgumentException if the appropriation's budget fiscal year
     *                                  cannot be parsed as a valid integer
     */
    public List<PayPeriod> getPayPeriods(Appropriation appropriation,
                                         PayPeriod currentPayPeriod) {

        Objects.requireNonNull(
                appropriation,
                "appropriation is required to determine the applicable fiscal year");

        Objects.requireNonNull(
                currentPayPeriod,
                "currentPayPeriod is required to determine the pay period range");

        int fiscalYear;
        try {
            fiscalYear = Integer.parseInt(appropriation.getBudgetFiscalYear());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid budget fiscal year: " + appropriation.getBudgetFiscalYear(), e);
        }

        LocalDate priorPayPeriodStartDate = currentPayPeriod.getStartDate().minusWeeks(2);

        int priorCalendarYear = fiscalYear - 1;

        LocalDate firstDayOfFiscalYear =
                LocalDate.of(priorCalendarYear, Month.OCTOBER, 1);

        LocalDate lastDayOfFiscalYear =
                LocalDate.of(fiscalYear, Month.SEPTEMBER, 30);

        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod e"
                        + " WHERE e.endDate >= :firstDayOfFiscalYear"
                        + " AND e.startDate <= :lastDayOfFiscalYear"
                        + " AND e.startDate >= :priorPayPeriodStartDate"
                        + " ORDER BY e.startDate")
                .parameter("firstDayOfFiscalYear", firstDayOfFiscalYear)
                .parameter("lastDayOfFiscalYear", lastDayOfFiscalYear)
                .parameter("priorPayPeriodStartDate", priorPayPeriodStartDate)
                .list();
    }

    /**
     * Retrieves appropriations that are eligible for processing beginning with
     * the fiscal year of the specified appropriation.
     * <p>
     * The fiscal year is determined from the appropriation's budget fiscal year.
     * Fiscal years are assumed to begin on October 1 of the preceding calendar
     * year and end on September 30 of the budget fiscal year.
     * </p>
     * <p>
     * The returned appropriations have a budget fiscal year greater than or
     * equal to the budget fiscal year of the specified appropriation. Results
     * are further restricted to fiscal years for which at least one pay period
     * exists within the applicable fiscal year date range.
     * </p>
     *
     * @param appropriation the appropriation whose budget fiscal year establishes
     *                      the minimum fiscal year for the search
     * @return a list of appropriations whose budget fiscal year is greater than
     * or equal to the specified appropriation's budget fiscal year
     * @throws NullPointerException     if {@code appropriation} is {@code null}
     * @throws IllegalArgumentException if the appropriation's budget fiscal year
     *                                  cannot be parsed as a valid integer
     */
    public List<Appropriation> fetchAppropriations(Appropriation appropriation) {
        int fiscalYear = Integer.parseInt(appropriation.getBudgetFiscalYear());

        int priorCalendarYear = fiscalYear - 1;

        LocalDate firstDayOfFiscalYear =
                LocalDate.of(priorCalendarYear, Month.OCTOBER, 1);

        LocalDate lastDayOfFiscalYear =
                LocalDate.of(fiscalYear, Month.SEPTEMBER, 30);

        return dataManager.load(Appropriation.class)
                .query("SELECT e FROM fis_Appropriation e"
                        + " WHERE e.budgetFiscalYear >= :budgetFiscalYear"
                        + " AND EXISTS (SELECT p FROM fis_PayPeriod p"
                        + " WHERE p.endDate >= :firstDayOfFiscalYear"
                        + " AND p.startDate <= :lastDayOfFiscalYear)")
                .parameter("budgetFiscalYear", appropriation.getBudgetFiscalYear())
                .parameter("firstDayOfFiscalYear", firstDayOfFiscalYear)
                .parameter("lastDayOfFiscalYear", lastDayOfFiscalYear)
                .list();
    }

    /**
     * Retrieves the current pay period based on the system date.
     * <p>
     * The current pay period is defined as the pay period with the most recent
     * start date that is on or before today's date. If multiple pay periods
     * satisfy the criteria, the pay period with the latest start date is
     * returned.
     * </p>
     *
     * @return the current pay period, or {@code null} if no pay period exists
     * with a start date on or before the current date
     */
    public PayPeriod fetchCurrentPayPeriod() {
        LocalDate today = LocalDate.now();

        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod e"
                        + " WHERE e.startDate <= :today"
                        + " ORDER BY e.startDate DESC")
                .parameter("today", today)
                .maxResults(1)
                .optional()
                .orElse(null);
    }

    /**
     * Retrieves the last pay period of the specified fiscal year.
     * <p>
     * The fiscal year is assumed to end on September 30. This method returns
     * the pay period with the latest start date that occurs before October 1
     * of the specified calendar year.
     * </p>
     * <p>
     * For example, when {@code calendarYear} is 2025, the method returns the
     * pay period with the greatest start date prior to October 1, 2025.
     * </p>
     *
     * @param calendarYear the calendar year whose fiscal year-ending pay period
     *                     should be retrieved
     * @return an {@link Optional} containing the last pay period of the fiscal
     * year, or an empty {@code Optional} if no matching pay period exists
     */
    public Optional<PayPeriod> findLastPayPeriodOfFiscalYear(int calendarYear) {
        LocalDate cutoff = LocalDate.of(calendarYear, Month.OCTOBER, 1);

        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod e"
                        + " WHERE e.payYear = :year AND e.startDate < :cutoff"
                        + " ORDER BY e.startDate desc")
                .parameter("year", calendarYear)
                .parameter("cutoff", cutoff)
                .maxResults(1)
                .optional();
    }

    /**
     * Returns the last day of the fiscal year associated with the specified
     * pay period.
     * <p>
     * The fiscal year is assumed to end on September 30. If the pay period
     * start date occurs after September 30 of the same calendar year, the
     * fiscal year end date for the following year is returned.
     * </p>
     * <p>
     * Examples:
     * <ul>
     *     <li>A pay period starting on June 15, 2025 returns September 30, 2025.</li>
     *     <li>A pay period starting on October 1, 2025 returns September 30, 2026.</li>
     * </ul>
     *
     * @param payPeriod the pay period used to determine the applicable fiscal year
     * @return the fiscal year end date (September 30) that falls on or after the
     * pay period start date
     */
    public LocalDate getFiscalYearEndDate(PayPeriod payPeriod) {
        LocalDate start = payPeriod.getStartDate();
        LocalDate fiscalYearEnd = LocalDate.of(start.getYear(), Month.SEPTEMBER, 30);

        if (fiscalYearEnd.isBefore(start)) {
            fiscalYearEnd = fiscalYearEnd.plusYears(1);
        }
        return fiscalYearEnd;
    }

    /**
     * Calculates the number of business days between the specified dates,
     * inclusive of both the start and end date.
     * <p>
     * Business days are defined as Monday through Friday. Saturdays and
     * Sundays are excluded from the count.
     * </p>
     * <p>
     * Examples:
     * <ul>
     *     <li>Monday to Friday returns {@code 5}</li>
     *     <li>Friday to Monday returns {@code 2}</li>
     *     <li>Saturday to Sunday returns {@code 0}</li>
     * </ul>
     *
     * @param startDate the beginning of the date range, inclusive
     * @param endDate   the end of the date range, inclusive
     * @return the number of business days between the specified dates,
     * excluding weekends
     */
    public int countBusinessDays(LocalDate startDate, LocalDate endDate) {
        return (int) startDate.datesUntil(endDate.plusDays(1))
                .filter(date -> date.getDayOfWeek() != DayOfWeek.SATURDAY
                        && date.getDayOfWeek() != DayOfWeek.SUNDAY)
                .count();
    }

    /**
     * Retrieves active positions associated with the specified division.
     * <p>
     * Positions are matched using the division's budget organization code
     * ({@code budgetOrg}), which corresponds to the position's
     * {@code jlCostOrgCd}. Inactive positions, identified by a status of
     * {@code "I"}, are excluded from the results.
     * </p>
     * <p>
     * The returned positions include their associated actions and the start
     * dates of the related pay periods to support action and staffing
     * calculations without requiring additional database fetches.
     * </p>
     * <p>
     * If the division does not have a budget organization code, an empty list
     * is returned.
     * </p>
     *
     * @param division the division whose positions should be retrieved
     * @return a list of active positions associated with the division, ordered
     * by position name; or an empty list if the division does not have
     * a budget organization code
     * @throws NullPointerException if {@code division} is {@code null}
     */
    public List<Position> fetchPositions(Division division) {
        Objects.requireNonNull(division, "division must not be null");

        String jlCostOrgCd = division.getBudgetOrg();
        if (jlCostOrgCd == null) {
            return List.of();
        }

        return dataManager.load(Position.class)
                .query("SELECT e FROM fis_Position e"
                        + " WHERE e.jlCostOrgCd = :jlCostOrgCd"
                        + " AND e.status <> 'I'"
                        + " ORDER BY e.name")
                .parameter("jlCostOrgCd", jlCostOrgCd)
                .fetchPlan(fp -> fp
                        .addFetchPlan(FetchPlan.BASE)
                        .add("actions", actionFp -> actionFp
                                .addFetchPlan(FetchPlan.BASE)
                                .add("payPeriod", payPeriodFp -> payPeriodFp
                                        .addFetchPlan(FetchPlan.BASE)
                                        .add("startDate"))))
                .list();
    }

    /**
     * Calculates the remaining projected bonus funding available for the specified
     * division.
     * <p>
     * The remaining projection is determined by subtracting the amount already
     * awarded from the total projected bonus funding recorded for the division.
     * </p>
     * <p>
     * If no bonus projection record exists for the division, {@code 0.0} is
     * returned.
     * </p>
     *
     * @param division the division whose remaining bonus projection amount should
     *                 be calculated
     * @return the projected bonus funding remaining after awarded bonuses have
     * been deducted, or {@code 0.0} if no projection record exists for
     * the division
     * @throws NullPointerException if {@code division} is {@code null}
     */
    public Double calculateRemainingBonusProjection(Division division) {
        Objects.requireNonNull(division, "division must not be null");

        return dataManager.loadValue("SELECT e.projection - e.awarded"
                                + " FROM fis_BonusProjection e"
                                + " WHERE e.division = :division",
                        Double.class)
                .parameter("division", division)
                .optional()
                .orElse(0.0);
    }

    /**
     * Retrieves all action codes ordered by nature of action code.
     *
     * @return a list of all action codes sorted in ascending order by
     * nature of action code
     */
    public List<ActionCode> getActionCodes() {
        return dataManager.load(ActionCode.class)
                .all()
                .sort(Sort.by("natureOfActionCode"))
                .list();
    }

    /**
     * Retrieves all pay periods from the specified starting pay period through
     * the final pay period of the corresponding fiscal year.
     * <p>
     * If the starting pay period begins on or after October 1, the pay period
     * is considered part of the following fiscal year. Otherwise, it is
     * considered part of the current fiscal year.
     * </p>
     * <p>
     * The returned list includes both the starting pay period and the final
     * pay period of the fiscal year and is ordered by pay period start date
     * in ascending order.
     * </p>
     *
     * @param startingPayPeriod the first pay period to include in the result set
     * @return a chronologically ordered list of pay periods from the specified
     * starting pay period through the final pay period of the
     * applicable fiscal year
     * @throws IllegalStateException if the final pay period for the fiscal year
     *                               cannot be found
     */
    public List<PayPeriod> fetchPayPeriodsThroughFiscalYearEnd(PayPeriod startingPayPeriod) {
        int calendarYear;
        if (startingPayPeriod.getStartDate().getMonthValue() >= Month.OCTOBER.getValue()) {
            calendarYear = startingPayPeriod.getPayYear() + 1;
        } else {
            calendarYear = startingPayPeriod.getPayYear();
        }
        PayPeriod finalPayPeriod = findLastPayPeriodOfFiscalYear(calendarYear)
                .orElseThrow(() -> new IllegalStateException(
                        "Unable to locate the final pay period for fiscal year " + calendarYear));
        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod  e"
                        + " WHERE e.startDate BETWEEN :firstStartDate AND :lastStartDate"
                        + " ORDER BY e.startDate")
                .parameter("firstStartDate", startingPayPeriod.getStartDate())
                .parameter("lastStartDate", finalPayPeriod.getStartDate())
                .list();
    }


    /**
     * Validates that the specified date is covered by an existing pay period.
     * <p>
     * A pay period is considered to cover the date when the date falls between
     * the pay period's start date and end date, inclusive. This validation is
     * performed before attempting to retrieve a range of pay periods to ensure
     * that the requested end date is represented within the pay period calendar.
     *
     * @param endDate the date that must be covered by an existing pay period;
     *                must not be {@code null}
     * @throws IllegalArgumentException if no pay period exists whose date range
     *                                  includes the specified end date
     */
    private void validatePayPeriodExistsForDate(LocalDate endDate) {
        boolean payPeriodExists = dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod e " +
                        "WHERE :endDate BETWEEN e.startDate AND e.endDate")
                .parameter("endDate", endDate)
                .maxResults(1)
                .optional()
                .isPresent();

        if (!payPeriodExists) {
            throw new IllegalArgumentException(
                    "No pay period exists that covers " + endDate);
        }
    }

    /**
     * Retrieves all pay periods beginning with the specified starting pay period
     * and ending with the pay period whose start date is on or before the supplied
     * end date.
     * <p>
     * Before retrieving the pay periods, this method verifies that the specified
     * end date is contained within a valid pay period. This prevents incomplete
     * results caused by requesting a date that extends beyond the configured pay
     * period calendar. However, this also assumes that all pay periods between
     * the starting pay period and the specified end date exist.
     * <p>
     * Results are ordered chronologically by pay period start date.
     *
     * @param startingPayPeriod the first pay period to include in the result set;
     *                          must not be {@code null}
     * @param endDate the ending date used to determine the final pay period to
     *                retrieve; must be covered by an existing pay period
     * @return a chronologically ordered list of pay periods whose start dates fall
     *         between the starting pay period's start date and the specified end
     *         date, inclusive
     * @throws IllegalArgumentException if the specified end date is not covered by
     *                                  an existing pay period
     */
    public List<PayPeriod> fetchPayPeriods(PayPeriod startingPayPeriod, LocalDate endDate) {
        validatePayPeriodExistsForDate(endDate);
        return dataManager.load(PayPeriod.class)
                .query("SELECT e FROM fis_PayPeriod  e"
                        + " WHERE e.startDate BETWEEN :firstStartDate AND :lastStartDate"
                        + " ORDER BY e.startDate")
                .parameter("firstStartDate", startingPayPeriod.getStartDate())
                .parameter("lastStartDate", endDate)
                .list();
    }
}
