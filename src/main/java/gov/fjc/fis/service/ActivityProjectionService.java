package gov.fjc.fis.service;

import gov.fjc.fis.entity.*;
import gov.fjc.fis.entity.dto.ActivityDto;
import gov.fjc.fis.entity.dto.ActivityProjectionDto;
import io.jmix.core.DataManager;
import io.jmix.core.entity.KeyValueEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component("fis_ActivityProjectionService")
public class ActivityProjectionService {

    private final DataManager dataManager;
    private final FundService fundService;
    private final AppropriationService appropriationService;

    public ActivityProjectionService(DataManager dataManager, FundService fundService,
                                     AppropriationService appropriationService) {
        this.dataManager = dataManager;
        this.fundService = fundService;
        this.appropriationService = appropriationService;
    }

    /**
     * Fetches non-zero projections for the given object category, ordered by
     * division, fund, activity number, major object class, then budget object class.
     * Why is object class included? Does the fund limitation cause any issues?
     */
    public List<ActivityProjection> fetchProjectionsByObjectCategory(ObjectCategory category) {
        return fetchProjectionsByObjectCategory(category,
                List.of(fundService.getAppropriationOneYearFund(), fundService.getAppropriationTwoYearFund()));
    }

    /**
     * can we include fetch plan in query without xml?
     */
    public List<ActivityProjection> fetchProjectionsByObjectCategory(ObjectCategory category, List<Fund> funds) {
        if (funds.isEmpty()) {
            return new ArrayList<>();
        }
        return dataManager.load(ActivityProjection.class)
                .query("SELECT e FROM fis_ActivityProjection e"
                        + " INNER JOIN fis_Activity act ON e.activity=act"
                        + " INNER JOIN fis_Fund fund ON act.fund=fund"
                        + " INNER JOIN fis_Division dv ON act.division=dv"
                        + " INNER JOIN fis_ObjectClass obj ON e.objectClass = obj"
                        + " INNER JOIN fis_ObjectCategory cat ON obj.objectCategory = cat"
                        + " WHERE cat = :category AND e.amount <> 0 AND act.fund in :funds"
                        + " ORDER BY dv.divisionCode, fund.fundCode, act.activityNumber, cat.majorObjectClass, obj.budgetObjectClass")
                .parameter("category", category)
                .parameter("funds", funds)
                .fetchPlan("activityProjection-fetch-plan")
                .list();
    }

    /**
     * Fetches non-zero projections for the given object class, ordered by
     * division, fund, activity number, major object class, then budget object class.
     */
    public List<ActivityProjection> fetchProjectionsByObjectClass(ObjectClass objectClass) {
        return dataManager.load(ActivityProjection.class)
                .query("SELECT e FROM fis_ActivityProjection e"
                        + " INNER JOIN fis_Activity act ON e.activity=act"
                        + " INNER JOIN fis_Fund fund ON act.fund=fund"
                        + " INNER JOIN fis_Division dv ON act.division=dv"
                        + " INNER JOIN fis_ObjectClass obj ON e.objectClass = obj"
                        + " INNER JOIN fis_ObjectCategory cat ON obj.objectCategory = cat"
                        + " WHERE obj = :objectClass AND e.amount <> 0"
                        + " ORDER BY dv.divisionCode, fund.fundCode, act.activityNumber, cat.majorObjectClass, obj.budgetObjectClass")
                .parameter("objectClass", objectClass)
                .fetchPlan("activityProjection-fetch-plan")
                .list();
    }


    /**
     * get projections
     *
     * @param appropriation Appropriation, used only to place amount in proper property
     * @param activities    List of Activity entities
     * @return List of KeyValueEntity
     */
    public List<KeyValueEntity> getProjectionsNew(Appropriation appropriation, List<ActivityDto> activities, boolean allowZeros) {
        if (activities.isEmpty()) {
            return new ArrayList<>();
        }
        Appropriation priorYear = appropriationService.getPreviousFiscalYear(appropriation);
        Fund oneYearFund = fundService.getAppropriationOneYearFund();
        Fund twoYearFund = fundService.getAppropriationTwoYearFund();
        var activityIds = activities.stream().map(ActivityDto::getId).toList();
        return dataManager.loadValues(
                        "SELECT e.id, fund.id, fund.fundCode, app.id, app.budgetFiscalYear, dv.id, dv.divisionCode, act.id, act.activityNumber,"
                                + " act.title, cat.id, cat.majorObjectClass, obj.id, obj.budgetObjectClass, e.amount,"
                                + " CASE WHEN dv.appropriation = :priorYear AND act.fund = :twoYearFund THEN e.amount ELSE 0 END,"
                                + " CASE WHEN dv.appropriation = :appropriation AND act.fund = :oneYearFund THEN e.amount ELSE 0 END,"
                                + " CASE WHEN dv.appropriation = :appropriation AND act.fund = :twoYearFund THEN e.amount ELSE 0 END"
                                + " FROM fis_ActivityProjection e"
                                + " INNER JOIN fis_Activity act ON act=e.activity"
                                + " INNER JOIN fis_Division dv ON dv=act.division"
                                + " INNER JOIN fis_Appropriation app ON app=dv.appropriation"
                                + " INNER JOIN fis_Fund fund ON fund=act.fund"
                                + " INNER JOIN fis_ObjectClass obj ON obj=e.objectClass"
                                + " INNER JOIN fis_ObjectCategory cat ON cat=obj.objectCategory"
                                + " WHERE e.activity.id IN :activities"
                                + " AND (:allowZeros = true OR e.amount <> 0)"
                                + " ORDER BY app.budgetFiscalYear, fund.fundCode, dv.divisionCode, act.activityNumber, obj.budgetObjectClass")
                .parameter("priorYear", priorYear)
                .parameter("appropriation", appropriation)
                .parameter("oneYearFund", oneYearFund)
                .parameter("twoYearFund", twoYearFund)
                .parameter("activities", activityIds)
                .parameter("allowZeros", allowZeros)
                .properties("id", "fundId", "fundCode", "appropriationId", "budgetFiscalYear", "divisionId", "divisionCode", "activityId", "activityNumber", "activityTitle", "categoryId", "majorObjectClass", "objectClassId", "budgetObjectClass", "amount", "prioryear", "oneyear", "twoyear")
                .list();
    }

    public List<KeyValueEntity> fetchProjectionSums(Appropriation appropriation, List<Fund> funds) {
        return dataManager.loadValues(
                        "SELECT cat.majorObjectClass, div.divisionCode, act.fund, sum(e.amount)"
                                + " FROM fis_ActivityProjection e"
                                + " INNER JOIN fis_ObjectClass obj ON obj = e.objectClass"
                                + " INNER JOIN fis_ObjectCategory cat ON cat = obj.objectCategory"
                                + " INNER JOIN fis_Activity act ON act = e.activity"
                                + " INNER JOIN fis_Division div ON div = act.division"
                                + " WHERE div.appropriation = :appropriation"
                                + " AND act.fund in :funds"
                                + " GROUP BY cat.majorObjectClass, div.divisionCode, act.fund"
                                + " ORDER BY cat.majorObjectClass, div.divisionCode, act.fund.fundCode")
                .properties("majorObjectClass", "divisionCode", "fund", "amount")
                .parameter("appropriation", appropriation)
                .parameter("funds", funds)
                .list();
    }

    public BigDecimal fetchProjectionTotal(Activity activity) {
        return dataManager.loadValue("SELECT COALESCE(SUM(e.amount),0)"
                        + " FROM fis_ActivityProjection e"
                        + " WHERE e.activity=:activity", BigDecimal.class)
                .parameter("activity", activity)
                .one();
    }

    public BigDecimal fetchProjectionTotal(List<Activity> activities) {
        if (activities.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return dataManager.loadValue("SELECT COALESCE(SUM(e.amount),0)"
                        + " FROM fis_ActivityProjection e"
                        + " WHERE e.activity IN :activities", BigDecimal.class)
                .parameter("activities", activities)
                .one();
    }

    public List<KeyValueEntity> fetchDivisionProjectionTotals(List<Division> divisions, Fund fund) {
        if (divisions.isEmpty()) {
            return List.of();
        }
        return dataManager.loadValues(
                        "SELECT e.fund, e.division, COALESCE(SUM(proj.amount),0)"
                                + " FROM fis_Activity e"
                                + " INNER JOIN fis_ActivityProjection proj ON e=proj.activity"
                                + " WHERE e.division IN :divisions AND e.fund=:fund"
                                + " GROUP BY e.fund, e.division")
                .parameter("divisions", divisions)
                .parameter("fund", fund)
                .properties("fund", "division", "amount")
                .list();
    }

    public List<ActivityProjectionDto> fetchProjectionDtos(Appropriation appropriation, List<ActivityDto> activityDtos, boolean allowZeros) {
        var projections = getProjectionsNew(appropriation, activityDtos, allowZeros);
        List<ActivityProjectionDto> projectionDtos = new ArrayList<>();
        ActivityProjectionDto dto;

        for (var kvEntity : projections) {
            dto = dataManager.create(ActivityProjectionDto.class);
            dto.setId(kvEntity.getValue("id"));
            dto.setFundId(kvEntity.getValue("fundId"));
            dto.setFundCode(kvEntity.getValue("fundCode"));
            dto.setAppropriationId(kvEntity.getValue("appropriationId"));
            dto.setBudgetFiscalYear(kvEntity.getValue("budgetFiscalYear"));
            dto.setDivisionId(kvEntity.getValue("divisionId"));
            dto.setDivisionCode(kvEntity.getValue("divisionCode"));
            dto.setActivityId(kvEntity.getValue("activityId"));
            dto.setActivityNumber(kvEntity.getValue("activityNumber"));
            dto.setActivityTitle(kvEntity.getValue("activityTitle"));
            dto.setCatagoryId(kvEntity.getValue("categoryId"));
            dto.setMajorObjectClass(kvEntity.getValue("majorObjectClass"));
            dto.setObjectClassId(kvEntity.getValue("objectClassId"));
            dto.setBudgetObjectClass(kvEntity.getValue("budgetObjectClass"));
            dto.setAmount(kvEntity.getValue("amount"));
            dto.setPriorTwoYearAmount(kvEntity.getValue("prioryear"));
            dto.setCurrentOneYearAmount(kvEntity.getValue("oneyear"));
            dto.setCurrentTwoYearAmount(kvEntity.getValue("twoyear"));
            projectionDtos.add(dto);
        }
        return projectionDtos;
    }

    /**
     * sum projections for activity, either travel or non-travel
     * quick and dirty for Nancy (Mike) 6/25/2025
     *
     * @param activityDto
     * @param travel
     * @return
     * @deprecated
     */
    public BigDecimal fetchProjectionTotal(ActivityDto activityDto, boolean travel) {
        return dataManager.loadValue("SELECT coalesce(sum(e.amount),0)"
                        + " FROM fis_ActivityProjection e"
                        + " INNER JOIN fis_Activity act ON act=e.activity"
                        + " INNER JOIN fis_ObjectClass obj ON obj=e.objectClass"
                        + " INNER JOIN fis_ObjectCategory cat ON cat=obj.objectCategory"
                        + " WHERE act.id = :activity"
                        + " AND ((:travel=TRUE AND cat.majorObjectClass='21')"
                        + " OR (:travel=FALSE AND cat.majorObjectClass <> '21'))", BigDecimal.class)
                .parameter("activity", activityDto.getId())
                .parameter("travel", travel)
                .one();
    }
}