package gov.fjc.fis.component.ckeditor;

import com.vaadin.flow.component.customfield.CustomField;
import com.wontlost.ckeditor.CKEditorPreset;
import com.wontlost.ckeditor.CKEditorTheme;
import com.wontlost.ckeditor.CKEditorType;
import com.wontlost.ckeditor.VaadinCKEditor;
import io.jmix.flowui.component.delegate.FieldDelegate;
import io.jmix.flowui.data.SupportsValueSource;
import io.jmix.flowui.data.ValueSource;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * A Jmix Flow UI field component that provides rich-text editing through
 * the Vaadin CKEditor add-on.
 *
 * <p>The component wraps a {@link VaadinCKEditor} in a Vaadin
 * {@link CustomField} whose model value is a {@link String}. It also
 * implements {@link SupportsValueSource}, allowing the field to participate
 * in Jmix data binding and to be associated with an entity property through
 * a {@link ValueSource}.</p>
 *
 * <p>By default, the field creates a classic editor using the
 * {@link CKEditorPreset#STANDARD} preset. The editor configuration can be
 * changed at runtime using {@link #configure(CKEditorPreset, CKEditorType)}.
 * Reconfiguring the editor preserves its current value.</p>
 *
 * <p>The component obtains its Jmix {@link FieldDelegate} from the Spring
 * {@link ApplicationContext} after dependency injection has completed.</p>
 *
 * @see VaadinCKEditor
 * @see CKEditorPreset
 * @see CKEditorType
 * @see SupportsValueSource
 * @see FieldDelegate
 *
 * @author Doug Mitchell
 */
public class CkEditorField extends CustomField<String>
        implements SupportsValueSource<String>,
        ApplicationContextAware,
        InitializingBean {

    /**
     * The Spring application context used to obtain the Jmix field delegate.
     */
    protected ApplicationContext applicationContext;

    /**
     * The Jmix delegate that manages the field's value source and data-binding
     * behavior.
     */
    protected FieldDelegate<CkEditorField, String, String> fieldDelegate;

    /**
     * The underlying CKEditor component used to edit and display rich-text
     * content.
     */
    private VaadinCKEditor editor;

    /**
     * Creates a CKEditor field with the standard preset and classic editor
     * type.
     */
    public CkEditorField() {
        rebuildEditor(CKEditorPreset.STANDARD, CKEditorType.CLASSIC);
    }

    /**
     * Supplies the Spring application context used to initialize this
     * component's Jmix field delegate.
     *
     * @param applicationContext the Spring application context; must not be
     *                           {@code null}
     */
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    /**
     * Initializes the Jmix field delegate after Spring has populated the
     * component's properties.
     *
     * <p>The delegate enables the component to use the Jmix value-source
     * infrastructure for binding the editor value to an entity property.</p>
     */
    @Override
    @SuppressWarnings("unchecked")
    public void afterPropertiesSet() {
        fieldDelegate = applicationContext.getBean(FieldDelegate.class, this);
    }

    /**
     * Returns the value source currently associated with this field.
     *
     * @return the field's value source, or {@code null} if no value source
     *         has been assigned
     */
    @Override
    public ValueSource<String> getValueSource() {
        return fieldDelegate.getValueSource();
    }

    /**
     * Associates this field with the specified Jmix value source.
     *
     * <p>The value source provides the connection between the field and the
     * entity property represented by the value source.</p>
     *
     * @param valueSource the value source to associate with this field, or
     *                    {@code null} to remove the existing association
     */
    @Override
    public void setValueSource(ValueSource<String> valueSource) {
        fieldDelegate.setValueSource(valueSource);
    }

    /**
     * Reconfigures the underlying CKEditor using the specified preset and
     * editor type.
     *
     * <p>This operation replaces the current editor instance while preserving
     * the field's existing value. A new editor is created with the requested
     * configuration and added to the custom field.</p>
     *
     * @param preset the CKEditor toolbar and feature preset to apply
     * @param type   the CKEditor presentation type to use
     */
    public void configure(CKEditorPreset preset, CKEditorType type) {
        String current = getValue();
        rebuildEditor(preset, type);
        setPresentationValue(current);
    }

    /**
     * Replaces the underlying editor with a new instance configured using the
     * specified preset and editor type.
     *
     * <p>If an editor is already present, it is removed before the replacement
     * is created. A value-change listener is registered on the new editor so
     * that changes to its content update the model value of this custom
     * field.</p>
     * @implNote does not allow height, minHeight, etc. and LIGHT mode is hardcoded.
     *
     * @param preset the CKEditor toolbar and feature preset to apply
     * @param type   the CKEditor presentation type to use
     */
    private void rebuildEditor(CKEditorPreset preset, CKEditorType type) {
        if (editor != null) {
            remove(editor);
        }

        editor = VaadinCKEditor.create()
                .withPreset(preset)
                .withType(type)
                .withTheme(CKEditorTheme.LIGHT)
                .build();

        editor.addValueChangeListener(event -> updateValue());
        add(editor);
    }

    /**
     * Generates the model value of this custom field from the content of the
     * underlying editor.
     *
     * @return the rich-text content held by the underlying CKEditor
     */
    @Override
    protected String generateModelValue() {
        return editor.getValue();
    }

    /**
     * Updates the underlying editor to display the specified model value.
     *
     * <p>A {@code null} model value is represented in the editor as an empty
     * string.</p>
     *
     * @param value the value to display, or {@code null} to clear the editor
     */
    @Override
    protected void setPresentationValue(String value) {
        editor.setValue(value == null ? "" : value);
    }
}