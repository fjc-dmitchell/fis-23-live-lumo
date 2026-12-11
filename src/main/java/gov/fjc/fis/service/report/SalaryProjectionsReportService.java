package gov.fjc.fis.service.report;

import gov.fjc.fis.service.PersonnelProjectionService;
import gov.fjc.fis.entity.Division;
import gov.fjc.fis.entity.dto.PositionDto;
import gov.fjc.fis.entity.personnel.PayPeriod;
import gov.fjc.fis.entity.personnel.PositionAction;
import gov.fjc.fis.reportdata.SalaryProjectionsReportData;
import io.jmix.core.DataManager;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component("fis_SalaryProjectionsReportService")
public class SalaryProjectionsReportService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("M/d/yy");
    private static final DecimalFormat PAY_FORMAT =
            new DecimalFormat("#,##0");
    private static final BigDecimal WORK_DAYS_PER_WEEK = BigDecimal.valueOf(5);

    private final DataManager dataManager;
    private final PersonnelProjectionService personnelProjectionService;

    public SalaryProjectionsReportService(DataManager dataManager, PersonnelProjectionService personnelProjectionService) {
        this.dataManager = dataManager;
        this.personnelProjectionService = personnelProjectionService;
    }

    public SalaryProjectionsReportData generateReportData(Division division,
                                                          PayPeriod startingPayPeriod,
                                                          LocalDate endDate,
                                                          BigDecimal benefitsRate,
                                                          BigDecimal ficaRate,
                                                          BigDecimal bonusProjection,
                                                          int scale) {

        var reportData = new SalaryProjectionsReportData(division, startingPayPeriod, endDate, benefitsRate, ficaRate);

//        var payPeriods = personnelProjectionService.fetchPayPeriodsThroughFiscalYearEnd(startingPayPeriod);
        var payPeriods = personnelProjectionService.fetchPayPeriods(startingPayPeriod, endDate);
        var positions = personnelProjectionService.fetchPositions(division);

        var startDate = startingPayPeriod.getStartDate();
//        var lastDayOfFiscalYear = personnelProjectionService.getFiscalYearEndDate(startingPayPeriod);
        var numberOfBusinessDays = personnelProjectionService.countBusinessDays(startDate, endDate);
        reportData.setNumberPaidDays(numberOfBusinessDays);

        List<PositionDto> positionDtos = new ArrayList<>();

        for (var position : positions) {
            var dto = dataManager.create(PositionDto.class);
            dto.setName(position.getName());
            dto.setTotalPay(position.getTotalPay());

            var stdHours = position.getStdHours();
            var hourlyRate = position.getHourlyRt();
            var projectionTotal = BigDecimal.ZERO;
            var lumpSum = BigDecimal.ZERO;
            var actionDescription = "";

            for (var payPeriod : payPeriods) {
                int totalDaysInPayPeriod;
                int daysBeforeAction = 10;
                if (payPeriod.getEndDate().isAfter(endDate)) {
                    totalDaysInPayPeriod = personnelProjectionService.countBusinessDays(
                            payPeriod.getStartDate(), endDate);
                } else {
                    totalDaysInPayPeriod = 10;
                }

                var actionStdHours = stdHours;
                var actionHourlyRate = hourlyRate;

                PositionAction actionInPeriod = position.getActions().stream()
                        .filter(a -> {
                            LocalDate d = a.getEffectiveDate();
                            return !d.isBefore(payPeriod.getStartDate())
                                    && !d.isAfter(payPeriod.getEndDate());
                        })
                        .max(Comparator.comparing(PositionAction::getEffectiveDate))
                        .orElse(null);

                if (actionInPeriod != null) {
                    if (!actionInPeriod.getEffectiveDate().isAfter(endDate)) {
                        actionStdHours = actionInPeriod.getStdHours();
                        actionHourlyRate = actionInPeriod.getHourlyRt();
                        var tempEffectiveDate = actionInPeriod.getEffectiveDate();
                        // terminations are effective at end of day
                        if (actionInPeriod.getActionCode().getNatureOfActionCode().startsWith("3")) {
                            tempEffectiveDate = actionInPeriod.getEffectiveDate().plusDays(1);
                        }
                        daysBeforeAction = personnelProjectionService.countBusinessDays(
                                payPeriod.getStartDate(), tempEffectiveDate.minusDays(1));
                        lumpSum = lumpSum.add(actionInPeriod.getLumpSumPayment());
                        actionDescription += formatMessage(actionInPeriod);
                        System.out.println("There has been an action for: " + position.getName());
                        System.out.println("Before # days: " + daysBeforeAction + " stdHours: " + stdHours + " hourlyRate: " + hourlyRate);
                        System.out.println("After # days: " + (totalDaysInPayPeriod - daysBeforeAction) + " stdHours: " + actionStdHours + " hourlyRate: " + actionHourlyRate);
                    }
                }
                var daysAfterAction = totalDaysInPayPeriod - daysBeforeAction;

                var amountBeforeAction = calculatePay(stdHours, hourlyRate, daysBeforeAction);
                var amountAfterAction = calculatePay(actionStdHours, actionHourlyRate, daysAfterAction);

                stdHours = actionStdHours;
                hourlyRate = actionHourlyRate;

                projectionTotal = projectionTotal.add(amountBeforeAction).add(amountAfterAction);

            }

//            dto.setProjectedSalary(scale(projectionTotal, scale));
//            dto.setLumpSumPayment(scale(lumpSum, scale));

            dto.setProjectedSalary(projectionTotal.setScale(0, RoundingMode.HALF_UP));
            dto.setLumpSumPayment(lumpSum.setScale(0, RoundingMode.HALF_UP));

            // hourly employees only receive FICA benefits, otherwise full benefit rate
            var positionBenefitRate = position.getGvtWorkSched().equalsIgnoreCase("I")
                    ? ficaRate
                    : benefitsRate;
            var salaryWithBenefits = dto.getProjectedSalary().multiply(positionBenefitRate).setScale(0, RoundingMode.HALF_UP);
            var lumpSomeWithFica = dto.getLumpSumPayment().multiply(ficaRate).setScale(0, RoundingMode.HALF_UP);
            dto.setProjectedBenefits(salaryWithBenefits.add(lumpSomeWithFica));

            dto.setActionDescription(actionDescription.trim());
            positionDtos.add(dto);
        }
        if (bonusProjection.signum() != 0) {
            var dto = dataManager.create(PositionDto.class);
            dto.setName("Projected bonuses");
            dto.setProjectedSalary(bonusProjection);
            var bonusBenefits = bonusProjection.multiply(ficaRate).setScale(0, RoundingMode.HALF_UP);
            dto.setLumpSumPayment(BigDecimal.ZERO);
            dto.setProjectedBenefits(bonusBenefits);
            positionDtos.add(dto);
        }
        reportData.setPositionDtos(positionDtos);
        return reportData;
    }

    /**
     * Calculates the pay associated with a personnel action for a specified
     * number of workdays.
     * <p>
     * The calculation derives a daily number of hours from the employee's
     * standard weekly hours based on a five-day workweek, then multiplies
     * the daily hours by the employee's hourly rate and the number of affected
     * days. The result is rounded to two decimal places using
     * {@link RoundingMode#HALF_UP}.
     *
     * @param standardHours the employee's standard weekly work hours
     * @param hourlyRate    the employee's hourly pay rate
     * @param numberOfDays  the number of workdays covered by the action
     * @return the calculated pay amount for the specified period
     */
    private BigDecimal calculatePay(BigDecimal standardHours,
                                    BigDecimal hourlyRate,
                                    int numberOfDays) {
        return standardHours
                .divide(WORK_DAYS_PER_WEEK, 6, RoundingMode.HALF_UP)
                .multiply(hourlyRate)
                .multiply(BigDecimal.valueOf(numberOfDays))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Formats a personnel action into a human-readable message.
     * <p>
     * The message includes the action title, effective date, total pay amount,
     * and, when applicable, the employee's standard hours for part-time actions.
     *
     * <p>Example output:</p>
     * <pre>
     * Promotion (1/15/27) - $2,500
     * Resignation (3/1/27) - $0. 20 hours
     * </pre>
     *
     * @param action the personnel action to format
     * @return a formatted summary message describing the action
     */
    private String formatMessage(PositionAction action) {
        String title = action.getActionCode().getTitle();
        String effectiveDate = action.getEffectiveDate().format(DATE_FORMATTER);
        String totalPay = PAY_FORMAT.format(action.getTotalPay());
        String hoursMessage = getHoursMessage(action.getStdHours());

        return "%s (%s) - $%s%s%n"
                .formatted(title, effectiveDate, totalPay, hoursMessage);
    }

    /**
     * Creates an optional standard-hours message for inclusion in a formatted
     * personnel action summary.
     * <p>
     * An hours message is returned only when the employee's standard work
     * schedule is less than a full-time 40-hour workweek. Full-time schedules
     * do not require additional notation and result in an empty string.
     *
     * @param standardHours the employee's standard weekly work hours
     * @return a formatted hours message, or an empty string when the employee
     * works a full-time schedule
     */
    private String getHoursMessage(BigDecimal standardHours) {
        return standardHours.compareTo(BigDecimal.valueOf(40)) < 0
                ? ". %s hours".formatted(standardHours)
                : "";
    }
}