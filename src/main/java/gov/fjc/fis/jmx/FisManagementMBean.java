package gov.fjc.fis.jmx;

import gov.fjc.fis.service.PersonnelProjectionService;
import org.springframework.jmx.export.annotation.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Exposes administrative and utility operations for the FIS application via
 * Java Management Extensions (JMX).
 * <p>
 * These operations are intended for occasional administrative, diagnostic,
 * and demonstration tasks through the Jmix JMX Console.
 * </p>
 *
 * @author Doug Mitchell
 */
@Component("fis_FisManagementMBean")
@ManagedResource(
        objectName = "gov.fjc.fis:type=FisManagement",
        description = "Administrative and utility JMX operations for the FIS application"
)
public class FisManagementMBean {

    /**
     * for demonstration purposes
     */
    private final PersonnelProjectionService personnelProjectionService;

    public FisManagementMBean(PersonnelProjectionService personnelProjectionService) {
        this.personnelProjectionService = personnelProjectionService;
    }

    /**
     * Counts the number of business days between two ISO-8601 date strings.
     * <p>
     * Parses the provided date strings into {@link LocalDate} instances and delegates
     * the calculation to {@link PersonnelProjectionService#countBusinessDays(LocalDate, LocalDate)}.
     * Primarily used for administrative verification and demonstrating Jmix JMX Console operations.
     * </p>
     *
     * @param startDate the start date in {@code YYYY-MM-DD} format
     * @param endDate   the end date in {@code YYYY-MM-DD} format
     * @return the number of business days between the specified dates, inclusive
     */
    @ManagedOperation(description = "Counts the number of business days between two dates (YYYY-MM-DD), inclusive")
    @ManagedOperationParameters({
            @ManagedOperationParameter(name = "startDate", description = "Start date in YYYY-MM-DD format"),
            @ManagedOperationParameter(name = "endDate", description = "End date in YYYY-MM-DD format")
    })
    public int countBusinessDays(String startDate, String endDate) {
        return personnelProjectionService.countBusinessDays(
                LocalDate.parse(startDate),
                LocalDate.parse(endDate));
    }

    /**
     * Number of user sessions to terminate
     */
    private int killSessions = 0;

    @ManagedAttribute(description = "Number of user sessions we want to randomly terminate")
    public int getKillSessions() {
        return killSessions;
    }

    @ManagedAttribute(description = "Updates the number of user sessions to randomly terminate")
    public void setKillSessions(int killSessions) {
        this.killSessions = killSessions;
    }
}
