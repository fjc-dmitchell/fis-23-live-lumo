/**
 * Provides integration between the Vaadin CKEditor add-on and the FIS
 * Jmix Flow UI application.
 *
 * <p>This package contains the custom component implementation, component
 * loader, and component registration classes necessary to use CKEditor as a
 * Jmix Flow UI component within XML view descriptors.</p>
 *
 * <p>The integration allows application developers to declare rich-text
 * editor fields using the {@code ckEditor} XML element and bind editor
 * content directly to entity properties through the standard Jmix data
 * binding infrastructure.</p>
 *
 * <p>Key components include:</p>
 * <ul>
 *     <li>{@link gov.fjc.fis.component.ckeditor.CkEditorField} - a custom
 *     Jmix field component that wraps the Vaadin CKEditor editor and
 *     supports entity property binding through a
 *     {@code ValueSource}.</li>
 *     <li>{@link gov.fjc.fis.component.ckeditor.CkEditorLoader} - loads and
 *     configures CKEditor components declared in Jmix XML view descriptors.</li>
 *     <li>{@link gov.fjc.fis.component.ckeditor.CkEditorRegistration} -
 *     registers the custom component and its loader with the Jmix component
 *     framework.</li>
 *     <li>ckeditor.xsd - XML schema definition for the custom component to
 *     declare ckEditor inside view XML descriptors.</li>
 * </ul>
 *
 * <p>Example usage in a view descriptor:</p>
 *
 * <pre>{@code
 * <view xmlns="http://jmix.io/schema/flowui/view"
 *       xmlns:fis="http://fjc.gov/schema/fis-ui-components">
 *
 *     <layout>
 *         <fis:ckEditor
 *                 id="notesEditor"
 *                 property="notes"
 *                 preset="STANDARD"
 *                 type="CLASSIC"/>
 *     </layout>
 * </view>
 * }</pre>
 *
 * <p>The custom component supports CKEditor presets and editor types exposed
 * by the underlying Vaadin CKEditor library while maintaining consistency
 * with standard Jmix field behavior and lifecycle management.</p>
 *
 * @implNote some attributes in the XML element are not supported and are ignored.
 * These include height, minHeight, etc. Also, LIGHT mode is hardcoded.
 * @author Doug Mitchell
 */
package gov.fjc.fis.component.ckeditor;
