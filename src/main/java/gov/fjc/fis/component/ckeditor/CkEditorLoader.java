package gov.fjc.fis.component.ckeditor;

import com.wontlost.ckeditor.CKEditorPreset;
import com.wontlost.ckeditor.CKEditorType;
import io.jmix.flowui.xml.layout.loader.AbstractComponentLoader;
import io.jmix.flowui.xml.layout.support.DataLoaderSupport;

/**
 * Loads and configures {@link CkEditorField} components declared in Jmix
 * Flow UI XML view descriptors.
 *
 * <p>The loader creates each field through the Jmix component factory and
 * applies the standard component attributes defined in the view descriptor,
 * including the component identifier, visibility, size, label, helper text,
 * enabled state, and value-related attributes.</p>
 *
 * <p>The optional {@code preset} and {@code type} XML attributes control the
 * CKEditor configuration. If either attribute is specified, the loader
 * configures the field using the supplied value and applies the following
 * default for any omitted attribute:</p>
 *
 * <ul>
 *     <li>{@link CKEditorPreset#STANDARD} for {@code preset}</li>
 *     <li>{@link CKEditorType#CLASSIC} for {@code type}</li>
 * </ul>
 *
 * <p>The loader also processes the {@code dataContainer} and {@code property}
 * attributes, allowing the field value to be bound to an entity property
 * through the Jmix data-binding infrastructure.</p>
 *
 * @see CkEditorField
 * @see CKEditorPreset
 * @see CKEditorType
 * @see DataLoaderSupport
 *
 * @author Doug Mitchell
 */
public class CkEditorLoader extends AbstractComponentLoader<CkEditorField> {

    /**
     * Creates a new {@link CkEditorField} using the Jmix component factory.
     *
     * <p>Using the component factory ensures that the field is created and
     * initialized according to the Jmix application context and component
     * lifecycle.</p>
     *
     * @return a new CKEditor field instance
     */
    @Override
    protected CkEditorField createComponent() {
        return factory.create(CkEditorField.class);
    }

    /**
     * Loads the component configuration from the current XML view element.
     *
     * <p>This method loads the standard Jmix field attributes, applies the
     * optional CKEditor {@code preset} and {@code type} settings, and binds
     * the field to the data container and entity property specified in the
     * view descriptor.</p>
     *
     * <p>The values of the {@code preset} and {@code type} attributes must
     * correspond to constants declared by {@link CKEditorPreset} and
     * {@link CKEditorType}, respectively.</p>
     *
     * @throws IllegalArgumentException if a configured {@code preset} or
     *                                  {@code type} does not match a
     *                                  corresponding enum constant
     */
    @Override
    public void loadComponent() {
        loadId(resultComponent, element);
        loadVisible(resultComponent, element);

        componentLoader().loadSizeAttributes(resultComponent, element);
        componentLoader().loadLabel(resultComponent, element);
        componentLoader().loadHelperText(resultComponent, element);
        componentLoader().loadEnabled(resultComponent, element);
        componentLoader().loadValueAndElementAttributes(resultComponent, element);

        String preset = element.attributeValue("preset");
        String type = element.attributeValue("type");

        if (preset != null || type != null) {
            resultComponent.configure(
                    preset != null
                            ? CKEditorPreset.valueOf(preset)
                            : CKEditorPreset.STANDARD,
                    type != null
                            ? CKEditorType.valueOf(type)
                            : CKEditorType.CLASSIC);
        }

        // Loads the dataContainer and property attributes and sets the ValueSource.
        applicationContext.getBean(DataLoaderSupport.class, context)
                .loadData(resultComponent, element);
    }
}