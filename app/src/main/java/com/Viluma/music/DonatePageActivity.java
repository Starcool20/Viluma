package com.Viluma.music;

import android.os.*;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.google.android.material.button.*;
import com.google.common.collect.ImmutableList;

public class DonatePageActivity extends AppCompatActivity {

	private AlertDialog dialog;
	private MaterialButton $0_50;
	private MaterialButton $1;
	private MaterialButton $5;
	private MaterialButton $10;
	private MaterialButton $50;
	private MaterialButton $100;
	private BillingClient billingClient;
	private final PurchasesUpdatedListener purchasesUpdatedListener = (billingResult, purchases) -> {
		if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK
				&& purchases != null) {
			for (Purchase purchase : purchases) {
				if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
					// Consume purchase so it can be bought again
					ConsumeParams consumeParams = ConsumeParams.newBuilder()
							.setPurchaseToken(purchase.getPurchaseToken())
							.build();

					billingClient.consumeAsync(consumeParams, (consumeResult, purchaseToken) -> hideDialog());
				} else {
					hideDialog();
				}
			}
		} else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.USER_CANCELED) {
			// User cancelled the purchase flow
			hideDialog();
		} else {
			// Handle other error codes
			hideDialog();
		}
	};

	@Override
	protected void onCreate(Bundle _savedInstanceState) {
		super.onCreate(_savedInstanceState);
		setContentView(R.layout.donate_page);
		initialize();
		initializeLogic();
	}

	private void initialize() {
		$0_50 = findViewById(R.id.btn0_50);
		$1 = findViewById(R.id.btn1);
		$5 = findViewById(R.id.btn5);
		$10 = findViewById(R.id.btn10);
		$50 = findViewById(R.id.btn50);
		$100 = findViewById(R.id.btn100);
	}

	private void initializeLogic() {
		initBillingClient();
		registerListeners();
		registerBillingClientListener();
	}

	private void registerListeners(){
		$0_50.setOnClickListener(v -> initiatePurchase("viluma_0.50"));

		$1.setOnClickListener(v -> initiatePurchase("viluma_1"));

		$5.setOnClickListener(v -> initiatePurchase("viluma_5"));

		$10.setOnClickListener(v -> initiatePurchase("viluma_10"));

		$50.setOnClickListener(v -> initiatePurchase("viluma_50"));

		$100.setOnClickListener(v -> initiatePurchase("viluma_100"));
	}

	private void initiatePurchase(String ID){
		showDialog();
		getPurchaseDetails(ID);
	}

	private void getPurchaseDetails(String ID){
		QueryProductDetailsParams queryProductDetailsParams =
				QueryProductDetailsParams.newBuilder()
						.setProductList(
								ImmutableList.of(
										QueryProductDetailsParams.Product.newBuilder()
												.setProductId(ID)
												.setProductType(BillingClient.ProductType.INAPP)
												.build()))
						.build();

		billingClient.queryProductDetailsAsync(
				queryProductDetailsParams,
                (billingResult, queryProductDetailsResult) -> {
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                        for (ProductDetails productDetails : queryProductDetailsResult.getProductDetailsList()) {
                            launchPurchase(productDetails);
                        }
                    }
                }
        );
	}

	private void launchPurchase(ProductDetails productDetails){
		ImmutableList<BillingFlowParams.ProductDetailsParams> productDetailsParamsList =
				ImmutableList.of(
						BillingFlowParams.ProductDetailsParams.newBuilder()
								// retrieve a value for "productDetails" by calling queryProductDetailsAsync()
								.setProductDetails(productDetails)
								.build()
				);

		BillingFlowParams billingFlowParams = BillingFlowParams.newBuilder()
				.setProductDetailsParamsList(productDetailsParamsList)
				.build();

// Launch the billing flow
		billingClient.launchBillingFlow(DonatePageActivity.this, billingFlowParams);
	}

	private void initBillingClient(){
		billingClient = BillingClient.newBuilder(this)
				.setListener(purchasesUpdatedListener)
				.enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build())
				.enableAutoServiceReconnection()
				.build();

		billingClient.startConnection(new BillingClientStateListener() {
			@Override
			public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
				if (billingResult.getResponseCode() ==  BillingClient.BillingResponseCode.OK) {
					// The BillingClient is ready. You can query purchases here.
					showToast("In-app purchase is ready");
					handleUnconsumedPurchases();
				}
			}
			@Override
			public void onBillingServiceDisconnected() {
				// Try to restart the connection on the next request to
				// Google Play by calling the startConnection() method.
				showToast("In-app purchase is not ready");
			}
		});
	}

	private void handleUnconsumedPurchases() {
		QueryPurchasesParams queryParams = QueryPurchasesParams.newBuilder()
				.setProductType(BillingClient.ProductType.INAPP)
				.build();

		billingClient.queryPurchasesAsync(queryParams, (billingResult, purchasesList) -> {
			if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && !purchasesList.isEmpty()) {
				for (Purchase purchase : purchasesList) {
					if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged()) {
						// For consumable products, consume them
						ConsumeParams consumeParams = ConsumeParams.newBuilder()
								.setPurchaseToken(purchase.getPurchaseToken())
								.build();

						billingClient.consumeAsync(consumeParams, (consumeResult, outToken) -> {
							// Optionally handle the result
						});
					}
				}
			}
		});
	}

	private void showToast(String msg){
		Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
	}

	private void showDialog(){
		AlertDialog.Builder builder = new AlertDialog.Builder(DonatePageActivity.this);
		builder.setCancelable(false);
		builder.setView(R.layout.progress_dialog);
		dialog = builder.create();
		dialog.setCanceledOnTouchOutside(false);
		if (dialog.getWindow() != null) return;
		dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
		dialog.getWindow().setGravity(Gravity.CENTER);
		dialog.show();
	}

	private void hideDialog(){
		if (dialog != null && dialog.isShowing()){
			dialog.dismiss();
		}
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();

		hideDialog();
	}

	private void registerBillingClientListener(){

	}
}