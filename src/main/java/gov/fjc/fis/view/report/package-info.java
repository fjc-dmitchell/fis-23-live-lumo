/**
 * Provides Jmix view controllers and supporting UI components used to execute
 * reports within the Financial Information System (FIS).
 *
 * <p>Views in this package are typically displayed as dialogs that collect
 * report parameters from the user, validate input, and initiate report
 * generation. These views serve as the presentation layer for reporting
 * functionality and coordinate interactions between users, report services,
 * and the Jmix reporting framework.</p>
 *
 * <p>Common responsibilities include:</p>
 * <ul>
 *     <li>Collecting report parameters such as fiscal years, funds,
 *         organizations, dates, and other filter criteria.</li>
 *     <li>Validating user input before report execution.</li>
 *     <li>Invoking report services or report runners to generate output.</li>
 *     <li>Providing access to report formats such as PDF, Excel, or other
 *         supported exports.</li>
 *     <li>Displaying report execution status, messages, and validation
 *         feedback to users.</li>
 * </ul>
 *
 * <p>These views are intended for interactive report execution and are not
 * responsible for implementing report business logic, data retrieval, or
 * report definitions, which are delegated to the appropriate service and
 * reporting layers.</p>
 *
 * @author Doug Mitchell
 */
package gov.fjc.fis.view.report;