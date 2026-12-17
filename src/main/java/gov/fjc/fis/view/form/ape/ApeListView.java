package gov.fjc.fis.view.form.ape;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.router.Route;
import gov.fjc.fis.entity.Appropriation;
import gov.fjc.fis.entity.Branch;
import gov.fjc.fis.entity.form.Ape;
import gov.fjc.fis.event.FiscalYearChangeEvent;
import gov.fjc.fis.service.AppropriationService;
import gov.fjc.fis.service.BranchService;
import gov.fjc.fis.service.FormService;
import gov.fjc.fis.view.main.MainView;
import io.jmix.core.LoadContext;
import io.jmix.core.session.SessionData;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.textfield.TypedTextField;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;

import java.util.List;

import static gov.fjc.fis.app.FisConstants.EDUCATION_DIVISION_CODE;


@Route(value = "apes", layout = MainView.class)
@ViewController(id = "fis_Ape.list")
@ViewDescriptor(path = "ape-list-view.xml")
@LookupComponent("apesDataGrid")
@DialogMode(width = "64em")
public class ApeListView extends StandardListView<Ape> {
    @Autowired
    private SessionData sessionData;
    @ViewComponent
    private CollectionLoader<Ape> apesDl;
    @ViewComponent
    private CollectionLoader<Branch> branchesDl;

    @Autowired
    private FormService formService;
    @Autowired
    private AppropriationService appropriationService;
    @Autowired
    private BranchService branchService;

    @ViewComponent
    private JmixButton showBfyBtn;
    @ViewComponent
    private TypedTextField<String> programTitleSearch;
    @ViewComponent
    private EntityComboBox<Branch> branchSearchField;
    @ViewComponent
    private TypedTextField<String> programContactSearch;

    private List<Appropriation> fiscalYears;

    @Subscribe
    public void onInit(final InitEvent event) {
        fiscalYears = appropriationService.getBfyFilterField(sessionData);
        branchesDl.load();
    }

    @Subscribe
    public void onBeforeShow(final BeforeShowEvent event) {
        setBfyBtnCaption();
    }

    @Install(to = "apesDl", target = Target.DATA_LOADER)
    private List<Ape> apesDlLoadDelegate(final LoadContext<Ape> loadContext) {
        return formService.fetchApes(fiscalYears, branchSearchField.getValue(), programTitleSearch.getValue(), programContactSearch.getValue());
    }

    @Install(to = "branchesDl", target = Target.DATA_LOADER)
    private List<Branch> branchesDlLoadDelegate(final LoadContext<Branch> loadContext) {
        return branchService.fetchBranchSearchList(fiscalYears, EDUCATION_DIVISION_CODE);
    }

    @Install(to = "branchSearchField", subject = "itemLabelGenerator")
    private Object branchSearchFieldItemLabelGenerator(final Branch branch) {
        return branch.getTitleAndCode();
    }

    @Subscribe("branchSearchField")
    public void onBranchSearchFieldComponentValueChange(final AbstractField.ComponentValueChangeEvent<EntityComboBox<Branch>, Branch> event) {
        apesDl.load();
    }

    @Subscribe("programTitleSearch")
    public void onProgramTitleSearchComponentValueChange(final AbstractField.ComponentValueChangeEvent<TypedTextField<String>, String> event) {
        apesDl.load();
    }

    @Subscribe("programContactSearch")
    public void onProgramContactSearchComponentValueChange(final AbstractField.ComponentValueChangeEvent<TypedTextField<String>, String> event) {
        apesDl.load();
    }

    private void setBfyBtnCaption() {
        if (fiscalYears.size() == 1) {
            var fiscalYear = fiscalYears.getFirst();
            showBfyBtn.setText("Show all for " + fiscalYear.getBudgetFiscalYear());
            return;
        }

        showBfyBtn.setText("Show Search BFYs");
    }

    @Subscribe(id = "showBfyBtn", subject = "clickListener")
    public void onShowBfyBtnClick(final ClickEvent<JmixButton> event) {
        branchSearchField.clear();
        programTitleSearch.clear();
        programContactSearch.clear();
        apesDl.load();
    }

    /**
     * Refreshes BFY-related UI state after a fiscal year change by
     * reloading available Budget Fiscal Year (BFY) values and updating
     * the BFY button caption.
     *
     * @param event the fiscal year change event
     */
    @Async
    @EventListener
    public void handleFiscalYearChange(FiscalYearChangeEvent event) {
        fiscalYears = appropriationService.getBfyFilterField(sessionData);
        setBfyBtnCaption();
    }
}
