package gov.fjc.fis.component.ckeditor;

import io.jmix.flowui.sys.registration.ComponentRegistration;
import io.jmix.flowui.sys.registration.ComponentRegistrationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the custom CKEditor component and its loader with the Jmix
 * Flow UI component infrastructure.
 *
 * <p>This configuration enables {@link CkEditorField} to be declared in
 * an XML view descriptor using the {@code ckEditor} element. When Jmix
 * encounters that element, it uses {@link CkEditorLoader} to create and
 * configure the component.</p>
 *
 * @see CkEditorField
 * @see CkEditorLoader
 * @see ComponentRegistration
 *
 * @author Doug Mitchell
 */
@Configuration
public class CkEditorRegistration {

    /**
     * Creates the Jmix component registration for {@link CkEditorField}.
     *
     * <p>The registration associates the {@code ckEditor} XML element
     * with {@link CkEditorLoader}, allowing Jmix to instantiate and
     * configure CKEditor fields defined in view descriptors.</p>
     *
     * @return the component registration for the custom CKEditor field
     */
    @Bean
    public ComponentRegistration ckEditorField() {
        return ComponentRegistrationBuilder.create(CkEditorField.class)
                .withComponentLoader("ckEditor", CkEditorLoader.class)
                .build();
    }
}