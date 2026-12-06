package gov.fjc.fis.app;

import gov.fjc.fis.entity.OutputType;
import io.jmix.reports.entity.ReportOutputType;

public final class ReportUtils {

    private ReportUtils() {
    }

    public static ReportOutputType getReportOutputType(OutputType outputType) {
        if (outputType == null) {
            return ReportOutputType.PDF;
        }
        return switch (outputType) {
            case PDF -> ReportOutputType.PDF;
            case EXCEL -> ReportOutputType.XLSX;
        };
    }
}
