package app.riseon;

import android.app.Activity;
import android.webkit.WebView;
import com.android.billingclient.api.*;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/** Google Play Billing: tek urun (riseon_pro), iki base plan (aylik, yillik). */
public class Billing implements PurchasesUpdatedListener {
    static final String PRODUCT = "riseon_pro";
    private final Activity act;
    private final WebView wv;
    private BillingClient bc;
    private ProductDetails details;

    Billing(Activity a, WebView w) {
        act = a; wv = w;
        bc = BillingClient.newBuilder(a).setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection().build();
    }

    private void js(final String code) {
        act.runOnUiThread(new Runnable() { public void run() { try { wv.evaluateJavascript(code, null); } catch (Exception e) {} } });
    }

    private void ready(final Runnable r) {
        if (bc.isReady()) { r.run(); return; }
        bc.startConnection(new BillingClientStateListener() {
            public void onBillingSetupFinished(BillingResult res) {
                if (res.getResponseCode() == BillingClient.BillingResponseCode.OK) r.run();
                else js("window.__buyErr&&__buyErr('billing-" + res.getResponseCode() + "')");
            }
            public void onBillingServiceDisconnected() {}
        });
    }

    private void load(final Runnable then) {
        List<QueryProductDetailsParams.Product> l = new ArrayList<>();
        l.add(QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT).setProductType(BillingClient.ProductType.SUBS).build());
        bc.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(l).build(), new ProductDetailsResponseListener() {
            public void onProductDetailsResponse(BillingResult r, QueryProductDetailsResult q) {
                List<ProductDetails> d = q.getProductDetailsList();
                if (r.getResponseCode() == BillingClient.BillingResponseCode.OK && d != null && !d.isEmpty()) {
                    details = d.get(0);
                    if (then != null) then.run();
                }
            }
        });
    }

    private ProductDetails.SubscriptionOfferDetails offer(String plan) {
        if (details == null || details.getSubscriptionOfferDetails() == null) return null;
        for (ProductDetails.SubscriptionOfferDetails o : details.getSubscriptionOfferDetails())
            if (plan.equals(o.getBasePlanId())) return o;
        return null;
    }

    private String price(ProductDetails.SubscriptionOfferDetails o) {
        List<ProductDetails.PricingPhase> p = o.getPricingPhases().getPricingPhaseList();
        return p.get(p.size() - 1).getFormattedPrice();
    }

    public void prices() {
        ready(new Runnable() { public void run() { load(new Runnable() { public void run() {
            try {
                JSONObject j = new JSONObject();
                ProductDetails.SubscriptionOfferDetails a = offer("aylik"), y = offer("yillik");
                if (a != null) j.put("aylik", price(a));
                if (y != null) j.put("yillik", price(y));
                js("window.__prices&&__prices(" + j + ")");
            } catch (Exception e) {}
        } }); } });
    }

    public void buy(final String plan) {
        ready(new Runnable() { public void run() {
            Runnable go = new Runnable() { public void run() {
                ProductDetails.SubscriptionOfferDetails o = offer(plan);
                if (o == null) { js("window.__buyErr&&__buyErr('plan-yok')"); return; }
                List<BillingFlowParams.ProductDetailsParams> pl = new ArrayList<>();
                pl.add(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).setOfferToken(o.getOfferToken()).build());
                bc.launchBillingFlow(act, BillingFlowParams.newBuilder().setProductDetailsParamsList(pl).build());
            } };
            if (details == null) load(go); else go.run();
        } });
    }

    public void restore() {
        ready(new Runnable() { public void run() {
            bc.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
                new PurchasesResponseListener() {
                    public void onQueryPurchasesResponse(BillingResult r, List<Purchase> l) { handle(l, true); }
                });
        } });
    }

    public void ack(String token) {
        bc.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build(), new AcknowledgePurchaseResponseListener() {
            public void onAcknowledgePurchaseResponse(BillingResult r) {}
        });
    }

    private void handle(List<Purchase> l, boolean quiet) {
        if (l == null) return;
        for (Purchase p : l) {
            if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED)
                js("window.__bought&&__bought({token:" + JSONObject.quote(p.getPurchaseToken()) + "})");
        }
    }

    @Override
    public void onPurchasesUpdated(BillingResult r, List<Purchase> l) {
        int c = r.getResponseCode();
        if (c == BillingClient.BillingResponseCode.OK) handle(l, false);
        else if (c == BillingClient.BillingResponseCode.USER_CANCELED) js("window.__buyErr&&__buyErr('cancel')");
        else js("window.__buyErr&&__buyErr('" + c + "')");
    }
}
