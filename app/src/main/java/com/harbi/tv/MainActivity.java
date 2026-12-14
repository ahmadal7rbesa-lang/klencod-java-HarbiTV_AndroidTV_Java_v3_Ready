package com.harbi.tv;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.harbi.tv.models.MediaItem;
import com.harbi.tv.network.ContentFetcher;
import com.harbi.tv.network.LibraryManager;
import com.harbi.tv.server.LocalPhoneServer;
import com.harbi.tv.ui.MediaAdapter;
import java.util.List;

public class MainActivity extends AppCompatActivity implements MediaAdapter.OnMediaListener, LocalPhoneServer.PhoneCommandListener {

    private ContentFetcher fetcher;
    private LibraryManager libraryManager;
    private LocalPhoneServer phoneServer;

    private RecyclerView recyclerRow1, recyclerRow2;
    private TextView txtRow1Title, txtRow2Title, txtHeroTitle, txtHeroOverview, txtPhoneIp;
    private ImageView imgHeroBackdrop;
    private Button btnHeroWatch, btnHeroLibrary;
    private LinearLayout searchContainer;
    private EditText edtSearch;

    private MediaItem currentHeroItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        LibraryManager.cleanAppCacheIfNeeded(this);

        fetcher = new ContentFetcher(this);
        libraryManager = new LibraryManager(this);

        initViews();
        setupNavigation();
        startPhoneBridgeServer();
        loadHomeContent();
    }

    private void initViews() {
        recyclerRow1 = findViewById(R.id.recycler_row1);
        recyclerRow2 = findViewById(R.id.recycler_row2);
        recyclerRow1.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        recyclerRow2.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        txtRow1Title = findViewById(R.id.txt_row1_title);
        txtRow2Title = findViewById(R.id.txt_row2_title);
        txtHeroTitle = findViewById(R.id.txt_hero_title);
        txtHeroOverview = findViewById(R.id.txt_hero_overview);
        txtPhoneIp = findViewById(R.id.txt_phone_ip);
        imgHeroBackdrop = findViewById(R.id.img_hero_backdrop);

        btnHeroWatch = findViewById(R.id.btn_hero_watch);
        btnHeroLibrary = findViewById(R.id.btn_hero_library);
        searchContainer = findViewById(R.id.search_container);
        edtSearch = findViewById(R.id.edt_search);

        btnHeroWatch.setOnClickListener(v -> {
            if (currentHeroItem != null) openDetails(currentHeroItem);
        });

        btnHeroLibrary.setOnClickListener(v -> {
            if (currentHeroItem != null) {
                libraryManager.toggleLibrary(currentHeroItem);
                updateHeroLibraryButton();
                Toast.makeText(this, "تم تحديث مكتبتي السحابية", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_do_search).setOnClickListener(v -> executeSearch(edtSearch.getText().toString()));
        edtSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                executeSearch(edtSearch.getText().toString());
                return true;
            }
            return false;
        });
    }

    private void setupNavigation() {
        findViewById(R.id.nav_home).setOnClickListener(v -> {
            searchContainer.setVisibility(View.GONE);
            loadHomeContent();
        });

        findViewById(R.id.nav_search).setOnClickListener(v -> {
            searchContainer.setVisibility(View.VISIBLE);
            edtSearch.requestFocus();
        });

        findViewById(R.id.nav_movies).setOnClickListener(v -> {
            searchContainer.setVisibility(View.GONE);
            txtRow1Title.setText("أحدث الأفلام العالمية");
            txtRow2Title.setText("أفلام أكشن وإثارة");
            fetcher.fetchCategory("movie/now_playing", "movie", items -> setRowData(recyclerRow1, items, true));
            fetcher.fetchCategory("discover/movie?with_genres=28,53", "movie", items -> setRowData(recyclerRow2, items, false));
        });

        findViewById(R.id.nav_series).setOnClickListener(v -> {
            searchContainer.setVisibility(View.GONE);
            txtRow1Title.setText("مسلسلات رائجة الآن");
            txtRow2Title.setText("أعلى المسلسلات تقييماً");
            fetcher.fetchCategory("tv/popular", "tv", items -> setRowData(recyclerRow1, items, true));
            fetcher.fetchCategory("tv/top_rated", "tv", items -> setRowData(recyclerRow2, items, false));
        });

        findViewById(R.id.nav_anime).setOnClickListener(v -> {
            searchContainer.setVisibility(View.GONE);
            txtRow1Title.setText("أحدث مسلسلات الأنمي");
            txtRow2Title.setText("أفلام أنمي مختارة");
            fetcher.fetchCategory("discover/tv?with_genres=16&with_original_language=ja", "tv", items -> setRowData(recyclerRow1, items, true));
            fetcher.fetchCategory("discover/movie?with_genres=16&with_original_language=ja", "movie", items -> setRowData(recyclerRow2, items, false));
        });

        findViewById(R.id.nav_library).setOnClickListener(v -> {
            searchContainer.setVisibility(View.GONE);
            List<MediaItem> saved = libraryManager.getLibrary();
            txtRow1Title.setText("مكتبتي المحفوظة (" + saved.size() + ")");
            txtRow2Title.setText("مقترحات قد تعجبك");
            setRowData(recyclerRow1, saved, !saved.isEmpty());
            fetcher.fetchCategory("movie/top_rated", "movie", items -> setRowData(recyclerRow2, items, saved.isEmpty()));
        });

        findViewById(R.id.nav_phone).setOnClickListener(v -> showPhoneLinkDialog());
        findViewById(R.id.nav_settings).setOnClickListener(v -> showSettingsDialog());
    }

    private void loadHomeContent() {
        txtRow1Title.setText("أفلام مقترحة وحديثة");
        txtRow2Title.setText("مسلسلات رائجة");
        fetcher.fetchCategory("trending/movie/week", "movie", items -> setRowData(recyclerRow1, items, true));
        fetcher.fetchCategory("trending/tv/week", "tv", items -> setRowData(recyclerRow2, items, false));
    }

    private void executeSearch(String query) {
        if (query == null || query.trim().isEmpty()) return;
        txtRow1Title.setText("نتائج البحث عن: " + query);
        fetcher.searchMulti(query.trim(), items -> setRowData(recyclerRow1, items, true));
    }

    private void setRowData(RecyclerView recycler, List<MediaItem> items, boolean updateHero) {
        recycler.setAdapter(new MediaAdapter(items, this));
        if (updateHero && items != null && !items.isEmpty()) {
            onMediaFocused(items.get(0));
        }
    }

    @Override
    public void onMediaFocused(MediaItem item) {
        currentHeroItem = item;
        txtHeroTitle.setText(item.title);
        txtHeroOverview.setText(item.overview);
        updateHeroLibraryButton();

        Glide.with(this)
                .load(item.getFullBackdropUrl())
                .centerCrop()
                .into(imgHeroBackdrop);
    }

    private void updateHeroLibraryButton() {
        if (currentHeroItem == null) return;
        boolean saved = libraryManager.isInLibrary(currentHeroItem.id);
        btnHeroLibrary.setText(saved ? R.string.remove_library : R.string.add_library);
    }

    @Override
    public void onMediaClicked(MediaItem item) {
        openDetails(item);
    }

    private void openDetails(MediaItem item) {
        Intent intent = new Intent(this, DetailsActivity.class);
        intent.putExtra("media_item", item);
        startActivity(intent);
    }

    private void startPhoneBridgeServer() {
        String pin = libraryManager.getPhonePin();
        phoneServer = new LocalPhoneServer(pin, this);
        phoneServer.start();
        String ip = LocalPhoneServer.getDeviceIpAddress();
        txtPhoneIp.setText("http://" + ip + ":" + LocalPhoneServer.PORT + "\nPIN: " + pin);
    }

    private void showPhoneLinkDialog() {
        String ip = LocalPhoneServer.getDeviceIpAddress();
        String pin = libraryManager.getPhonePin();
        String url = "http://" + ip + ":" + LocalPhoneServer.PORT;
        new AlertDialog.Builder(this)
                .setTitle("📱 ربط الهاتف مع Harbi TV")
                .setMessage("1. افتح الرابط التالي في متصفح جوالك (على نفس الشبكة):\n" + url +
                            "\n\n2. أدخل رمز الحماية (PIN): " + pin +
                            "\n\nتستطيع من جوالك إرسال أسماء الأفلام، روابط البث المباشرة، أو روابط الإضافات السحابية.")
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void showSettingsDialog() {
        EditText input = new EditText(this);
        input.setHint("أدخل مفتاح TMDB API الخاص بك (اختياري)");
        input.setText(libraryManager.getTmdbKey());

        new AlertDialog.Builder(this)
                .setTitle("⚙️ إعدادات Harbi TV")
                .setMessage("عدد الإضافات السحابية المفعلة: " + libraryManager.getAddons().size() + "\nلتحديث مفتاح TMDB API:")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String newKey = input.getText().toString().trim();
                    if (!newKey.isEmpty()) {
                        libraryManager.saveTmdbKey(newKey);
                        Toast.makeText(this, "تم حفظ مفتاح TMDB بنجاح", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    @Override
    public void onSearchFromPhone(String query) {
        runOnUiThread(() -> {
            searchContainer.setVisibility(View.VISIBLE);
            edtSearch.setText(query);
            executeSearch(query);
        });
    }

    @Override
    public void onPlayUrlFromPhone(String url) {
        runOnUiThread(() -> {
            Intent intent = new Intent(this, PlayerActivity.class);
            intent.putExtra("stream_url", url);
            intent.putExtra("playback_key", "direct_" + url.hashCode());
            startActivity(intent);
        });
    }

    @Override
    public void onAddonAddedFromPhone(String addonUrl) {
        runOnUiThread(() -> {
            libraryManager.saveCustomAddon(addonUrl);
            Toast.makeText(this, "تمت إضافة المصدر السحابي من الهاتف بنجاح!", Toast.LENGTH_LONG).show();
        });
    }

    @Override
    public void onTmdbKeyUpdatedFromPhone(String apiKey) {
        runOnUiThread(() -> {
            if (apiKey != null && !apiKey.isEmpty()) {
                libraryManager.saveTmdbKey(apiKey);
                Toast.makeText(this, "تم تحديث مفتاح TMDB من الهاتف!", Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (phoneServer != null) phoneServer.stop();
    }
}