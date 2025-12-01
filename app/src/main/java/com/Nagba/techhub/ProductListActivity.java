package com.Nagba.techhub;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Transaction;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProductListActivity extends AppCompatActivity
        implements ProductAdapter.OnItemActionListener {

    private static final String TAG = "ProductListActivity";
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private CollectionReference productCollection;
    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private Button addProductButton;
    private Button logoutButton;

    private final String OWNER_UID = "fawDMKyKR5cVu2No7PUHH05JKcq2";
    private boolean isOwner = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        productCollection = db.collection("products");

        recyclerView = findViewById(R.id.product_recycler_view);
        logoutButton = findViewById(R.id.logout_button);
        addProductButton = findViewById(R.id.add_product_button);

        determineUserRole();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(new ArrayList<Product>(), this, isOwner);
        recyclerView.setAdapter(adapter);

        logoutButton.setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(ProductListActivity.this, MainActivity.class));
            finish();
        });

        addProductButton.setOnClickListener(v -> showAddProductDialog());

        readProducts();
    }

    private void determineUserRole() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            if (user.getUid().equals(OWNER_UID)) {
                isOwner = true;
                Toast.makeText(this, "Logged in as Owner", Toast.LENGTH_SHORT).show();
            } else {
                isOwner = false;
                Toast.makeText(this, "Logged in as Customer", Toast.LENGTH_SHORT).show();
            }
        }
        addProductButton.setVisibility(isOwner ? View.VISIBLE : View.GONE);
    }

    private void readProducts() {
        productCollection.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Product> products = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Product product = document.toObject(Product.class);
                        product.setId(document.getId());
                        products.add(product);
                    }
                    Log.d(TAG, "Fetched " + products.size() + " products.");
                    adapter.setProducts(products, isOwner);
                })
                .addOnFailureListener(e -> Log.w(TAG, "Error reading documents.", e));
    }


    private void showAddProductDialog() {
        if (!isOwner) return;

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_product, null);
        final EditText nameEditText = dialogView.findViewById(R.id.edit_text_product_name);
        final EditText priceEditText = dialogView.findViewById(R.id.edit_text_product_price);
        final EditText quantityEditText = dialogView.findViewById(R.id.edit_text_product_quantity);

        new AlertDialog.Builder(this)
                .setTitle("Add New Product")
                .setView(dialogView)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = nameEditText.getText().toString().trim();
                    String priceStr = priceEditText.getText().toString().trim();
                    String quantityStr = quantityEditText.getText().toString().trim();

                    if (name.isEmpty() || priceStr.isEmpty() || quantityStr.isEmpty()) {
                        Toast.makeText(ProductListActivity.this, "Please fill all fields.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        double price = Double.parseDouble(priceStr);
                        int quantity = Integer.parseInt(quantityStr);
                        createProduct(name, price, quantity);
                    } catch (NumberFormatException e) {
                        Toast.makeText(ProductListActivity.this, "Invalid number format for price or quantity.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createProduct(String name, double price, int quantity) {
        Map<String, Object> productData = new HashMap<>();
        productData.put("name", name);
        productData.put("price", price);
        productData.put("description", "User-defined product.");
        productData.put("quantity", quantity);

        productCollection.add(productData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(ProductListActivity.this, "Product '" + name + "' added!", Toast.LENGTH_SHORT).show();
                    documentReference.update("id", documentReference.getId());
                    readProducts();
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error adding document", e);
                    Toast.makeText(ProductListActivity.this, "Error adding product: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }


    @Override
    public void onBuyClick(Product product) {
        showBuyProductDialog(product);
    }

    private void showBuyProductDialog(Product product) {
        if (isOwner) {
            Toast.makeText(this, "Owners cannot buy items.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (product.getQuantity() <= 0) {
            Toast.makeText(this, product.getName() + " is OUT OF STOCK!", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_buy_product, null);
        final TextView productNameTextView = dialogView.findViewById(R.id.text_view_product_name);
        final EditText quantityEditText = dialogView.findViewById(R.id.edit_text_buy_quantity);
        final TextView stockTextView = dialogView.findViewById(R.id.text_view_available_stock);
        final TextView totalPriceTextView = dialogView.findViewById(R.id.text_view_total_price);
        final RadioGroup paymentRadioGroup = dialogView.findViewById(R.id.radio_group_payment);

        // Setup Price Formatters
        final Locale philippinesLocale = new Locale("en", "PH");
        final NumberFormat phpFormat = NumberFormat.getCurrencyInstance(philippinesLocale);

        String singleItemPrice = phpFormat.format(product.getPrice()).replace("PHP", "₱").trim();
        productNameTextView.setText("Buying: " + product.getName() + " (@" + singleItemPrice + " each)");
        stockTextView.setText("Available Stock: " + product.getQuantity());
        quantityEditText.setText("1");

        double initialTotal = product.getPrice() * 1;
        String formattedTotal = phpFormat.format(initialTotal).replace("PHP", "₱").trim();
        totalPriceTextView.setText("Total: " + formattedTotal);


        quantityEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                try {
                    int quantity = s.toString().isEmpty() ? 0 : Integer.parseInt(s.toString());
                    double newTotal = product.getPrice() * quantity;

                    String newFormattedTotal = phpFormat.format(newTotal).replace("PHP", "₱").trim();
                    totalPriceTextView.setText("Total: " + newFormattedTotal);

                } catch (NumberFormatException e) {
                    totalPriceTextView.setText("Total: Invalid Quantity");
                }
            }
        });

        new AlertDialog.Builder(this)
                .setTitle("Specify Quantity & Payment")
                .setView(dialogView)
                .setPositiveButton("Buy", (dialog, which) -> {
                    String quantityStr = quantityEditText.getText().toString().trim();
                    if (quantityStr.isEmpty() || quantityStr.equals("0")) {
                        Toast.makeText(ProductListActivity.this, "Quantity must be greater than zero.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        int quantityToBuy = Integer.parseInt(quantityStr);

                        int selectedId = paymentRadioGroup.getCheckedRadioButtonId();
                        String paymentMethod = (selectedId == R.id.radio_card) ? "Card" : "Cash";

                        buyProduct(product, quantityToBuy, paymentMethod);

                    } catch (NumberFormatException e) {
                        Toast.makeText(ProductListActivity.this, "Invalid quantity entered.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void buyProduct(Product product, int quantityToBuy, String paymentMethod) {
        if (quantityToBuy <= 0) {
            Toast.makeText(this, "Quantity must be greater than zero.", Toast.LENGTH_SHORT).show();
            return;
        }

        DocumentReference productRef = productCollection.document(product.getId());

        db.runTransaction((Transaction.Function<Void>) transaction -> {
            DocumentSnapshot snapshot = transaction.get(productRef);
            Long currentQuantityLong = snapshot.getLong("quantity");
            int currentQuantity = currentQuantityLong != null ? currentQuantityLong.intValue() : 0;

            if (currentQuantity < quantityToBuy) {
                try {
                    throw new Exception("Insufficient stock. Only " + currentQuantity + " available.");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            int newQuantity = currentQuantity - quantityToBuy;
            transaction.update(productRef, "quantity", newQuantity);
            return null;

        }).addOnSuccessListener(aVoid -> {
            String message = "Purchased " + quantityToBuy + "x " + product.getName() + " via " + paymentMethod + "!";
            Toast.makeText(ProductListActivity.this, message, Toast.LENGTH_LONG).show();
            readProducts();
        }).addOnFailureListener(e -> {
            if (e.getMessage() != null && e.getMessage().contains("Insufficient stock")) {
                Toast.makeText(ProductListActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(ProductListActivity.this, "Transaction failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                Log.e(TAG, "Transaction failed.", e);
            }
        });
    }



    @Override
    public void onDeleteClick(Product product) {
        if (!isOwner) {
            Toast.makeText(this, "Only the owner can delete items.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (product.getId() != null) {
            deleteProduct(product.getId(), product.getName());
        } else {
            Toast.makeText(this, "Error: Cannot delete product without ID.", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteProduct(String productId, String productName) {
        productCollection.document(productId).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(ProductListActivity.this, productName + " removed!", Toast.LENGTH_SHORT).show();
                    readProducts();
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error deleting document", e);
                    Toast.makeText(ProductListActivity.this, "Error deleting product: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}