package gov.fjc.fis.service;

import gov.fjc.fis.entity.Appropriation;
import gov.fjc.fis.entity.Branch;
import gov.fjc.fis.entity.form.Ape;
import io.jmix.core.DataManager;
import io.jmix.core.FetchPlan;
import org.springframework.stereotype.Component;

import java.util.List;

@Component("fis_FormService")
public class FormService {
    private final DataManager dataManager;

    public FormService(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    public List<Ape> fetchApes(List<Appropriation> appropriations,
                               Branch branch,
                               String title,
                               String contact) {

        boolean filterByBranch = branch != null;
        boolean filterByTitle = title != null && !title.isBlank();
        boolean filterByContact = contact != null && !contact.isBlank();

        return dataManager.load(Ape.class)
                .query("SELECT e FROM fis_Ape e"
                        + " WHERE e.division.appropriation IN :appropriations"
                        + " AND (:filterByBranch = FALSE OR e.branch.branchCode = :branchCode)"
                        + " AND (:filterByTitle = FALSE OR e.title LIKE :title)"
                        + " AND (:filterByContact = FALSE OR e.programLeader LIKE :contactName OR e.programSupport LIKE :contactName)"
                        + "ORDER BY e.division.appropriation.budgetFiscalYear DESC")
                .parameter("appropriations", appropriations)
                .parameter("filterByBranch", filterByBranch)
                .parameter("branchCode",
                        filterByBranch ? branch.getBranchCode() : null)
                .parameter("filterByTitle", filterByTitle)
                .parameter("title",
                        filterByTitle ? "%" + title.trim() + "%" : null)
                .parameter("filterByContact", filterByContact)
                .parameter("contactName",
                        filterByContact ? "%" + contact.trim() + "%" : null)
                .fetchPlan(fp -> {
                    fp.addFetchPlan(FetchPlan.BASE);
                    fp.add("division", div -> div.addFetchPlan(FetchPlan.BASE));
                    fp.add("activity", act -> {
                        act.addFetchPlan(FetchPlan.BASE);
                        act.add("fund", fund -> fund.addFetchPlan(FetchPlan.BASE));
                    });
                })
                .list();
    }

}
