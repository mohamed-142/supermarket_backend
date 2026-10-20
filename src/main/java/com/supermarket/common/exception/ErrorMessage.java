package com.supermarket.common.exception;

/**
 * Every error a user can see. The text lives in {@code messages.properties} (English) and
 * {@code messages_ar.properties} (Arabic) under {@link #key()}; {@code {0}}, {@code {1}}... are filled
 * with the arguments given when the exception is thrown.
 * <p>
 * Exceptions only accept these constants, never free text, so no untranslated message can reach a user.
 */
public enum ErrorMessage {

    // --- employees and sign-in ---
    EMPLOYEE_NOT_FOUND("error.employee.notFound"),
    EMPLOYEE_USERNAME_NOT_FOUND("error.employee.usernameNotFound"),
    EMPLOYEE_USERNAME_TAKEN("error.employee.usernameTaken"),
    AUTH_BAD_CREDENTIALS("error.auth.badCredentials"),
    AUTH_ACCOUNT_DISABLED("error.auth.accountDisabled"),
    AUTH_ACCOUNT_LOCKED("error.auth.accountLocked"),
    AUTH_FAILED("error.auth.failed"),
    AUTH_REQUIRED("error.auth.required"),
    ACCESS_DENIED("error.auth.accessDenied"),

    // --- cashier sessions ---
    SESSION_NOT_FOUND("error.session.notFound"),
    SESSION_ALREADY_OPEN("error.session.alreadyOpen"),
    SESSION_ALREADY_CLOSED("error.session.alreadyClosed"),
    SESSION_NOT_OWNER("error.session.notOwner"),
    NO_OPEN_SESSION("error.session.noneOpen"),

    // --- categories ---
    CATEGORY_NOT_FOUND("error.category.notFound"),
    CATEGORY_NAME_TAKEN("error.category.nameTaken"),
    CATEGORY_IN_USE("error.category.inUse"),

    // --- customers ---
    CUSTOMER_NOT_FOUND("error.customer.notFound"),
    CUSTOMER_PHONE_TAKEN("error.customer.phoneTaken"),
    ADDRESS_NOT_FOUND("error.address.notFound"),
    LEDGER_ENTRY_NOT_FOUND("error.ledger.notFound"),
    LEDGER_SALE_ENTRY_MANUAL("error.ledger.saleEntryManual"),

    // --- products and scanning ---
    PRODUCT_NOT_FOUND("error.product.notFound"),
    PRODUCT_BARCODE_NOT_FOUND("error.product.barcodeNotFound"),
    PRODUCT_SKU_TAKEN("error.product.skuTaken"),
    PRODUCT_BARCODE_TAKEN("error.product.barcodeTaken"),
    PRODUCT_WEIGHED_SKU_FORMAT("error.product.weighedSkuFormat"),
    PRODUCT_STOCK_NOT_WHOLE("error.product.stockNotWhole"),
    SCAN_NO_MATCH("error.scan.noMatch"),
    SCALE_LABEL_UNKNOWN_SKU("error.scaleLabel.unknownSku"),
    SCALE_LABEL_CHECK_DIGIT("error.scaleLabel.checkDigit"),
    SCALE_LABEL_NOT_SOLD_BY_WEIGHT("error.scaleLabel.notSoldByWeight"),
    SCALE_LABEL_NOT_SOLD_BY_WEIGHT_OR_VOLUME("error.scaleLabel.notSoldByWeightOrVolume"),

    // --- sales ---
    SALE_NOT_FOUND("error.sale.notFound"),
    SALE_RECEIPT_NOT_FOUND("error.sale.receiptNotFound"),
    SALE_DISCOUNT_TOO_HIGH("error.sale.discountTooHigh"),
    SALE_PRODUCT_UNAVAILABLE("error.sale.productUnavailable"),
    SALE_QUANTITY_NOT_WHOLE("error.sale.quantityNotWhole"),
    SALE_INSUFFICIENT_STOCK("error.sale.insufficientStock"),

    // --- stock movements ---
    STOCK_QUANTITY_NOT_WHOLE("error.stock.quantityNotWhole"),
    STOCK_INSUFFICIENT("error.stock.insufficient"),
    STOCK_MOVEMENT_NOT_MANUAL("error.stock.movementNotManual"),

    // --- suppliers ---
    SUPPLIER_NOT_FOUND("error.supplier.notFound"),
    SUPPLIER_MOBILE_TAKEN("error.supplier.mobileTaken"),
    SUPPLIER_BUILT_IN("error.supplier.builtIn"),
    SUPPLIER_NO_IMAGE("error.supplier.noImage"),
    SUPPLIER_INACTIVE("error.supplier.inactive"),

    // --- photos and files ---
    FILE_NOT_AN_IMAGE("error.file.notAnImage"),
    FILE_TOO_LARGE("error.file.tooLarge"),
    FILE_MISSING("error.file.missing"),
    UPLOAD_TOO_LARGE("error.file.uploadTooLarge"),
    FILE_STORAGE_UNAVAILABLE("error.file.storageUnavailable"),

    // --- deliveries ---
    DELIVERY_NOT_FOUND("error.delivery.notFound"),
    DELIVERY_PHOTO_NOT_FOUND("error.delivery.photoNotFound"),
    DELIVERY_EXTERNAL_NOTE_REQUIRED("error.delivery.externalNoteRequired"),
    DELIVERY_TOO_MANY_PHOTOS("error.delivery.tooManyPhotos"),
    DELIVERY_LINE_NO_PRODUCT("error.delivery.lineNoProduct"),
    DELIVERY_LINE_PRODUCT_NOT_FOUND("error.delivery.lineProductNotFound"),
    DELIVERY_LINE_PRODUCT_INACTIVE("error.delivery.lineProductInactive"),
    DELIVERY_LINE_DUPLICATE("error.delivery.lineDuplicate"),
    DELIVERY_LINE_QUANTITY_MISSING("error.delivery.lineQuantityMissing"),
    DELIVERY_LINE_QUANTITY_INVALID("error.delivery.lineQuantityInvalid"),
    DELIVERY_LINE_QUANTITY_NOT_WHOLE("error.delivery.lineQuantityNotWhole"),
    DELIVERY_LINE_UNIT_COST_MISSING("error.delivery.lineUnitCostMissing"),
    DELIVERY_LINE_UNIT_COST_INVALID("error.delivery.lineUnitCostInvalid"),
    DELIVERY_SUPPLIER_FIXED("error.delivery.supplierFixed"),
    DELIVERY_ALREADY_EXTERNAL("error.delivery.alreadyExternal"),
    DELIVERY_ALREADY_CANCELLED("error.delivery.alreadyCancelled"),
    DELIVERY_CANCEL_INSUFFICIENT_STOCK("error.delivery.cancelInsufficientStock"),

    // --- request problems caught by the global handler ---
    PARAMETER_INVALID("error.request.parameterInvalid"),
    PARAMETER_MISSING("error.request.parameterMissing"),
    REQUEST_BODY_INVALID("error.request.bodyInvalid"),
    DUPLICATE_VALUE("error.request.duplicateValue"),
    CONSTRAINT_VIOLATED("error.request.constraintViolated"),
    ENDPOINT_NOT_FOUND("error.request.endpointNotFound"),
    UNEXPECTED("error.unexpected");

    private final String key;

    ErrorMessage(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
