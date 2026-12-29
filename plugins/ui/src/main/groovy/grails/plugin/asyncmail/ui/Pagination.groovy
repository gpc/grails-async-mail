package grails.plugin.asyncmail.ui

import groovy.transform.CompileStatic

/**
 * The pages that the pagination of the delivery log links to, so that it stays short however many pages there are.
 */
@CompileStatic
final class Pagination {

    /**
     * How many pages on each side of the current page the pagination links to.
     */
    static final int RADIUS = 2

    private Pagination() {}

    /**
     * @param currentPage the page that is shown, counted from 1
     * @param pageCount the number of pages
     * @return the numbers of the first and the last page and of the pages around the current one, in order, with
     *         {@code null} for each gap between them. A gap of a single page gives that page instead.
     */
    static List<Integer> pageNumbers(int currentPage, int pageCount) {
        final shown = ([1, pageCount] + ((currentPage - RADIUS)..(currentPage + RADIUS)).toList())
                .findAll { it >= 1 && it <= pageCount }
                .toSorted()
                .unique()
        final numbers = [] as List<Integer>
        var previous = 0
        for (page in shown) {
            if (page - previous == 2) {
                numbers << previous + 1
            } else if (page - previous > 2) {
                numbers << null
            }
            numbers << page
            previous = page
        }
        numbers
    }
}
