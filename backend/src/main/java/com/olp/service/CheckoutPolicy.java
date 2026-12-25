package com.olp.service;
/** Versioned policy shown before every normal checkout and retained with order acceptance. */
public final class CheckoutPolicy {
    private CheckoutPolicy(){}
    public static final String VERSION="refund-2026-11-v1";
    public static final String TEXT="Refunds: request a full or partial refund within 30 days of purchase. Approved refunds restore the original simulated gateway/wallet sources and revoke course access. Simulator refunds are recorded immediately when processed; pending requests await confirmation. Exceptional requests require administrator approval. No real money moves.";
    public static final String LIVE_VERSION="refund-2026-12-live-v1";
    public static final String LIVE_TEXT="Refunds: request a full or partial refund within 30 days of purchase. Approved refunds return to the original payment method and wallet, and revoke course access. Your bank may take several working days to credit the amount. Later requests require administrator approval.";
    public static String version(PaymentGateway gateway){return gateway!=null && gateway.isLive()?LIVE_VERSION:VERSION;}
    public static String text(PaymentGateway gateway){return gateway!=null && gateway.isLive()?LIVE_TEXT:TEXT;}
}
