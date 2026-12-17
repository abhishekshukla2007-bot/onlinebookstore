package com.bookstore.common.constant;

/**
 * Constants for pagination parameters and defaults.
 */
public final class PaginationConstants {

    public static final int MIN_PAGE_NUMBER = 0;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 100;

    public static final String DEFAULT_PAGE_NUMBER = "0";
    public static final String DEFAULT_PAGE_SIZE = "10";

    //The private constructor prevents unnecessary instantiation of this utility class
    private PaginationConstants() {
    }
}