package gov.fjc.fis.service;

import gov.fjc.fis.app.BigDecimalUtils;
import gov.fjc.fis.entity.dto.ActivityProjectionDto;
import gov.fjc.fis.entity.dto.ActivityReimbursementDto;
import gov.fjc.fis.entity.dto.ObjectCategoryDto;
import gov.fjc.fis.entity.dto.ObligationDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Predicate;

import static gov.fjc.fis.app.FisConstants.OBBBA_DIVISION_CODE;

/**
 * used by Budget Request report. Should be static method,not a component.
 */
@Component("fis_CategoryFundTypeAggregator")
public class CategoryFundTypeAggregator {

//    private static final String OBBBA_DIVISION_CODE = "9";

    private final Predicate<ObligationDto> isDiscretionaryOb =
            o -> !OBBBA_DIVISION_CODE.equals(o.getDivisionCode());
    private final Predicate<ObligationDto> isObbbaOb =
            o -> OBBBA_DIVISION_CODE.equals(o.getDivisionCode());

    private final Predicate<ActivityProjectionDto> isDiscretionaryProj =
            p -> !OBBBA_DIVISION_CODE.equals(p.getDivisionCode());
    private final Predicate<ActivityProjectionDto> isObbbaProj =
            p -> OBBBA_DIVISION_CODE.equals(p.getDivisionCode());

    private final Predicate<ActivityReimbursementDto> isDiscretionaryReimb =
            r -> !OBBBA_DIVISION_CODE.equals(r.getDivisionCode());
    private final Predicate<ActivityReimbursementDto> isObbbaReimb =
            r -> OBBBA_DIVISION_CODE.equals(r.getDivisionCode());

    public void accumulateFundTypes(
            ObjectCategoryDto dto,
            List<ObligationDto> ob,
            List<ActivityProjectionDto> proj,
            List<ActivityReimbursementDto> reimb) {
        // DISCRETIONARY (regular appropriation)
        dto.addDiscretionaryObligated(
                BigDecimalUtils.sum(ob, isDiscretionaryOb, ObligationDto::getCurrentOneYearObligated));
        dto.addDiscretionaryDisbursed(
                BigDecimalUtils.sum(ob, isDiscretionaryOb, ObligationDto::getCurrentOneYearDisbursed));
        dto.addDiscretionaryProjected(
                BigDecimalUtils.sum(proj, isDiscretionaryProj, ActivityProjectionDto::getCurrentOneYearAmount));
        dto.addDiscretionaryReimbursed(
                BigDecimalUtils.sum(reimb, isDiscretionaryReimb, ActivityReimbursementDto::getCurrentOneYearAmount));

        // One Big Beautiful Bill Act (OBBBA)
        dto.addMandatoryObligated(
                BigDecimalUtils.sum(ob, isObbbaOb, ObligationDto::getCurrentOneYearObligated));
        dto.addMandatoryDisbursed(
                BigDecimalUtils.sum(ob, isObbbaOb, ObligationDto::getCurrentOneYearDisbursed));
        dto.addMandatoryProjected(
                BigDecimalUtils.sum(proj, isObbbaProj, ActivityProjectionDto::getCurrentOneYearAmount));
        dto.addMandatoryReimbursed(
                BigDecimalUtils.sum(reimb, isObbbaReimb, ActivityReimbursementDto::getCurrentOneYearAmount));
    }
}