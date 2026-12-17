package gov.fjc.fis.view.form.ape;

import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.Route;
import gov.fjc.fis.entity.form.Ape;
import gov.fjc.fis.view.main.MainView;
import io.jmix.flowui.view.*;


@Route(value = "apes/:id", layout = MainView.class)
@ViewController(id = "fis_Ape.detail")
@ViewDescriptor(path = "ape-detail-view.xml")
@EditedEntityContainer("apeDc")
public class ApeDetailView extends StandardDetailView<Ape> {
    @ViewComponent
    private Paragraph createdByString;

    @Subscribe
    public void onBeforeShow(final BeforeShowEvent event) {
        var ape = getEditedEntity();
        createdByString.setText(ape.getCreatedByString());
    }

}
