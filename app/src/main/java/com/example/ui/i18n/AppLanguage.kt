package com.example.ui.i18n

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BazaarMagenta
import com.example.ui.theme.BazaarRoyalPurple

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val shortBadge: String
) {
    ENGLISH("en", "English", "English", "EN"),
    HINDI("hi", "हिन्दी", "Hindi", "हि"),
    HINGLISH("hi-Latn", "Hinglish", "Hindi (English)", "HI"),
    BENGALI("bn", "বাংলা", "Bengali", "বা"),
    MARATHI("mr", "मराठी", "Marathi", "म"),
    TAMIL("ta", "தமிழ்", "Tamil", "த"),
    TELUGU("te", "తెలుగు", "Telugu", "తె"),
    GUJARATI("gu", "ગુજરાતી", "Gujarati", "ગુ");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

data class AppStrings(
    val navShop: String,
    val navCart: String,
    val navOrders: String,
    val navAccount: String,
    val sellChip: String,
    val sellerHub: String,
    val openSellerHub: String,
    val searchPlaceholder: String,
    val deliveringTo: String,
    val setAddressHint: String,
    val moodForYou: String,
    val moodTech: String,
    val moodFashion: String,
    val moodHome: String,
    val moodTrend: String,
    val catAll: String,
    val catGroceries: String,
    val catBeauty: String,
    val catSports: String,
    val catElectronics: String,
    val catFashion: String,
    val catHome: String,
    val catBooks: String,
    val offSuffix: String,
    val bestSeller: String,
    val withCod: String,
    val onlineOnly: String,
    val easyReturn: String,
    val topDeal: String,
    val soldOut: String,
    val zoomLabel: String,
    val sidesLabel: String,
    val saveLabel: String,
    val addToCart: String,
    val orderNow: String,
    val wishlistTitle: String,
    val wishlistEmptyTitle: String,
    val wishlistEmptyHint: String,
    val filterTitle: String,
    val resetAll: String,
    val applyFilters: String,
    val clearLabel: String,
    val foundSuffix: String,
    val inStockOnly: String,
    val noProductsFound: String,
    val noProductsHint: String,
    val upToOffFormat: String,
    val liveOfferLabel: String,
    val languageTitle: String,
    val languageSubtitle: String,
    val changeLanguage: String,
    val deliveryDetailsTitle: String,
    val editLabel: String,
    val helplineTitle: String,
    val messageSupport: String,
    val signOut: String,
    val sortFeatured: String,
    val sortBestDeals: String,
    val sortPriceLow: String,
    val sortPriceHigh: String,
    val sortTopRated: String
)

private val EnglishStrings = AppStrings(
    navShop = "Shop",
    navCart = "Cart",
    navOrders = "Orders",
    navAccount = "Account",
    sellChip = "Sell",
    sellerHub = "Seller Hub",
    openSellerHub = "Open Seller Hub",
    searchPlaceholder = "Search by Keyword or Product ID",
    deliveringTo = "Delivering to",
    setAddressHint = "Set delivery address & PIN code",
    moodForYou = "For You",
    moodTech = "Tech",
    moodFashion = "Fashion",
    moodHome = "Home",
    moodTrend = "Trend",
    catAll = "All Items",
    catGroceries = "Groceries",
    catBeauty = "Beauty",
    catSports = "Sports",
    catElectronics = "Electronics",
    catFashion = "Fashion",
    catHome = "Home",
    catBooks = "Books",
    offSuffix = "off",
    bestSeller = "BEST SELLER",
    withCod = "with COD",
    onlineOnly = "Online UPI Prepaid Only",
    easyReturn = "7-Day Easy Return",
    topDeal = "Top Deal",
    soldOut = "Sold Out",
    zoomLabel = "Zoom",
    sidesLabel = "Sides",
    saveLabel = "Save",
    addToCart = "Add to Cart",
    orderNow = "Order Now",
    wishlistTitle = "Saved Wishlist",
    wishlistEmptyTitle = "No favorites saved yet",
    wishlistEmptyHint = "Tap the heart icon on any NB Shop product to save it here.",
    filterTitle = "Sort & Filter",
    resetAll = "Reset All",
    applyFilters = "Apply Filters",
    clearLabel = "Clear",
    foundSuffix = "found",
    inStockOnly = "In Stock Only",
    noProductsFound = "No Matching Products",
    noProductsHint = "Try clearing search or changing category filters.",
    upToOffFormat = "Up to %d%% OFF",
    liveOfferLabel = "LIVE OFFER",
    languageTitle = "App Language",
    languageSubtitle = "Choose your preferred NB Shop language",
    changeLanguage = "Change",
    deliveryDetailsTitle = "Delivery & Mobile Details",
    editLabel = "Edit",
    helplineTitle = "NB Shop Helpline & Support",
    messageSupport = "Message Admin Support",
    signOut = "Sign out",
    sortFeatured = "For You",
    sortBestDeals = "Best Deals",
    sortPriceLow = "Price ↑",
    sortPriceHigh = "Price ↓",
    sortTopRated = "Top Rated"
)

private val HindiStrings = AppStrings(
    navShop = "शॉप",
    navCart = "कार्ट",
    navOrders = "ऑर्डर",
    navAccount = "अकाउंट",
    sellChip = "बेचें",
    sellerHub = "सेलर हब",
    openSellerHub = "सेलर हब खोलें",
    searchPlaceholder = "सामान का नाम या प्रोडक्ट आईडी खोजें",
    deliveringTo = "डिलीवरी पता:",
    setAddressHint = "डिलीवरी पता और पिन कोड जोड़ें",
    moodForYou = "आपके लिए",
    moodTech = "टेक",
    moodFashion = "फ़ैशन",
    moodHome = "होम",
    moodTrend = "ट्रेंड",
    catAll = "सभी सामान",
    catGroceries = "किराना",
    catBeauty = "ब्यूटी",
    catSports = "स्पोर्ट्स",
    catElectronics = "इलेक्ट्रॉनिक्स",
    catFashion = "फ़ैशन",
    catHome = "होम",
    catBooks = "किताबें",
    offSuffix = "छूट",
    bestSeller = "बेस्ट सेलर",
    withCod = "COD के साथ",
    onlineOnly = "केवल ऑनलाइन UPI भुगतान",
    easyReturn = "7-दिन आसान रिटर्न",
    topDeal = "बड़ा ऑफ़र",
    soldOut = "स्टॉक खत्म",
    zoomLabel = "ज़ूम",
    sidesLabel = "फ़ोटो",
    saveLabel = "बचत",
    addToCart = "कार्ट में जोड़ें",
    orderNow = "अभी ऑर्डर करें",
    wishlistTitle = "पसंदीदा सामान",
    wishlistEmptyTitle = "अभी कोई पसंदीदा सामान नहीं है",
    wishlistEmptyHint = "किसी भी प्रोडक्ट पर दिल वाले आइकन को दबाकर यहाँ सेव करें।",
    filterTitle = "क्रम और फ़िल्टर",
    resetAll = "रीसेट करें",
    applyFilters = "लागू करें",
    clearLabel = "हटाएँ",
    foundSuffix = "मिले",
    inStockOnly = "केवल उपलब्ध सामान",
    noProductsFound = "कोई सामान नहीं मिला",
    noProductsHint = "खोज या कैटेगरी फ़िल्टर हटाकर फिर देखें।",
    upToOffFormat = "%d%% तक की छूट",
    liveOfferLabel = "लाइव ऑफ़र",
    languageTitle = "ऐप की भाषा",
    languageSubtitle = "अपनी पसंद की भाषा चुनें",
    changeLanguage = "बदलें",
    deliveryDetailsTitle = "डिलीवरी और मोबाइल जानकारी",
    editLabel = "बदलें",
    helplineTitle = "NB Shop हेल्पलाइन और सहायता",
    messageSupport = "सपोर्ट टीम को मैसेज करें",
    signOut = "लॉग आउट",
    sortFeatured = "आपके लिए",
    sortBestDeals = "बड़े ऑफ़र",
    sortPriceLow = "कीमत ↑",
    sortPriceHigh = "कीमत ↓",
    sortTopRated = "टॉप रेटेड"
)

private val HinglishStrings = AppStrings(
    navShop = "Shop",
    navCart = "Cart",
    navOrders = "Orders",
    navAccount = "Account",
    sellChip = "Bechein",
    sellerHub = "Seller Hub",
    openSellerHub = "Seller Hub Kholein",
    searchPlaceholder = "Product naam ya ID search karein",
    deliveringTo = "Delivery:",
    setAddressHint = "Delivery address aur PIN code dalein",
    moodForYou = "Aapke Liye",
    moodTech = "Tech",
    moodFashion = "Fashion",
    moodHome = "Home",
    moodTrend = "Trend",
    catAll = "Sab Items",
    catGroceries = "Groceries",
    catBeauty = "Beauty",
    catSports = "Sports",
    catElectronics = "Electronics",
    catFashion = "Fashion",
    catHome = "Home",
    catBooks = "Books",
    offSuffix = "off",
    bestSeller = "BEST SELLER",
    withCod = "COD ke saath",
    onlineOnly = "Sirf Online UPI",
    easyReturn = "7-Din Easy Return",
    topDeal = "Top Deal",
    soldOut = "Stock Khatam",
    zoomLabel = "Zoom",
    sidesLabel = "Photos",
    saveLabel = "Bachat",
    addToCart = "Cart Mein Dalein",
    orderNow = "Abhi Order Karein",
    wishlistTitle = "Saved Wishlist",
    wishlistEmptyTitle = "Koi favorite saved nahi hai",
    wishlistEmptyHint = "Kisi bhi product par heart icon daba kar save karein.",
    filterTitle = "Sort & Filter",
    resetAll = "Reset Karein",
    applyFilters = "Apply Karein",
    clearLabel = "Clear",
    foundSuffix = "mile",
    inStockOnly = "Sirf In-Stock",
    noProductsFound = "Koi Product Nahi Mila",
    noProductsHint = "Search ya filter hata kar dubara dekhein.",
    upToOffFormat = "%d%% tak OFF",
    liveOfferLabel = "LIVE OFFER",
    languageTitle = "App Language",
    languageSubtitle = "Apni pasand ki bhasha chunein",
    changeLanguage = "Badlein",
    deliveryDetailsTitle = "Delivery & Mobile Details",
    editLabel = "Edit",
    helplineTitle = "NB Shop Helpline & Support",
    messageSupport = "Support ko Message Karein",
    signOut = "Sign out",
    sortFeatured = "Aapke Liye",
    sortBestDeals = "Best Offer",
    sortPriceLow = "Price ↑",
    sortPriceHigh = "Price ↓",
    sortTopRated = "Top Rated"
)

private val BengaliStrings = EnglishStrings.copy(
    navShop = "শপ",
    navCart = "কার্ট",
    navOrders = "অর্ডার",
    navAccount = "অ্যাকাউন্ট",
    sellChip = "বিক্রি",
    searchPlaceholder = "পণ্য বা আইডি খুঁজুন",
    deliveringTo = "ডেলিভারি:",
    setAddressHint = "ঠিকানা ও পিন কোড দিন",
    moodForYou = "আপনার জন্য",
    moodTrend = "ট্রেন্ড",
    catAll = "সব পণ্য",
    offSuffix = "ছাড়",
    withCod = "COD সহ",
    easyReturn = "৭ দিনের রিটার্ন",
    soldOut = "শেষ",
    saveLabel = "সাশ্রয়",
    addToCart = "কার্টে যোগ করুন",
    orderNow = "অর্ডার করুন",
    upToOffFormat = "%d%% পর্যন্ত ছাড়",
    liveOfferLabel = "লাইভ অফার",
    languageTitle = "অ্যাপের ভাষা",
    languageSubtitle = "আপনার পছন্দের ভাষা বাছাই করুন",
    changeLanguage = "বদলান",
    signOut = "সাইন আউট"
)

private val MarathiStrings = EnglishStrings.copy(
    navShop = "शॉप",
    navCart = "कार्ट",
    navOrders = "ऑर्डर",
    navAccount = "खाते",
    sellChip = "विका",
    searchPlaceholder = "उत्पादन किंवा आयडी शोधा",
    deliveringTo = "डिलिव्हरी:",
    setAddressHint = "पत्ता आणि पिन कोड जोडा",
    moodForYou = "तुमच्यासाठी",
    moodTrend = "ट्रेंड",
    catAll = "सर्व वस्तू",
    offSuffix = "सूट",
    withCod = "COD सह",
    easyReturn = "7 दिवस सोपा रिटर्न",
    saveLabel = "बचत",
    addToCart = "कार्टमध्ये जोडा",
    orderNow = "आता ऑर्डर करा",
    upToOffFormat = "%d%% पर्यंत सूट",
    liveOfferLabel = "लाइव्ह ऑफर",
    languageTitle = "अॅप भाषा",
    languageSubtitle = "तुमच्या आवडीची भाषा निवडा",
    changeLanguage = "बदला",
    signOut = "साइन आउट"
)

private val TamilStrings = EnglishStrings.copy(
    navShop = "கடை",
    navCart = "கார்ட்",
    navOrders = "ஆர்டர்கள்",
    navAccount = "கணக்கு",
    sellChip = "விற்க",
    searchPlaceholder = "பொருள் அல்லது ID தேடுங்கள்",
    deliveringTo = "டெலிவரி:",
    setAddressHint = "முகவரி மற்றும் PIN சேர்க்கவும்",
    moodForYou = "உங்களுக்காக",
    catAll = "அனைத்தும்",
    offSuffix = "தள்ளுபடி",
    withCod = "COD உடன்",
    saveLabel = "சேமிப்பு",
    addToCart = "கார்ட்டில் சேர்",
    orderNow = "இப்போது ஆர்டர் செய்",
    upToOffFormat = "%d%% வரை தள்ளுபடி",
    liveOfferLabel = "நேரடி சலுகை",
    languageTitle = "பயன்பாட்டு மொழி",
    languageSubtitle = "உங்களுக்கு விருப்பமான மொழியைத் தேர்ந்தெடுக்கவும்",
    changeLanguage = "மாற்று",
    signOut = "வெளியேறு"
)

private val TeluguStrings = EnglishStrings.copy(
    navShop = "షాప్",
    navCart = "కార్ట్",
    navOrders = "ఆర్డర్లు",
    navAccount = "ఖాతా",
    sellChip = "అమ్మండి",
    searchPlaceholder = "ఉత్పత్తి లేదా ID వెతకండి",
    deliveringTo = "డెలివరీ:",
    setAddressHint = "చిరునామా మరియు PIN జోడించండి",
    moodForYou = "మీ కోసం",
    catAll = "అన్నీ",
    offSuffix = "తగ్గింపు",
    withCod = "COD తో",
    saveLabel = "పొదుపు",
    addToCart = "కార్ట్‌లో చేర్చండి",
    orderNow = "ఆర్డర్ చేయండి",
    upToOffFormat = "%d%% వరకు తగ్గింపు",
    liveOfferLabel = "లైవ్ ఆఫర్",
    languageTitle = "యాప్ భాష",
    languageSubtitle = "మీకు నచ్చిన భాషను ఎంచుకోండి",
    changeLanguage = "మార్చండి",
    signOut = "సైన్ అవుట్"
)

private val GujaratiStrings = EnglishStrings.copy(
    navShop = "શોપ",
    navCart = "કાર્ટ",
    navOrders = "ઓર્ડર",
    navAccount = "એકાઉન્ટ",
    sellChip = "વેચો",
    searchPlaceholder = "પ્રોડક્ટ અથવા ID શોધો",
    deliveringTo = "ડિલિવરી:",
    setAddressHint = "સરનામું અને PIN કોડ ઉમેરો",
    moodForYou = "તમારા માટે",
    catAll = "બધું",
    offSuffix = "ડિસ્કાઉન્ટ",
    withCod = "COD સાથે",
    saveLabel = "બચત",
    addToCart = "કાર્ટમાં ઉમેરો",
    orderNow = "ઓર્ડર કરો",
    upToOffFormat = "%d%% સુધી છૂટ",
    liveOfferLabel = "લાઇવ ઓફર",
    languageTitle = "એપની ભાષા",
    languageSubtitle = "તમારી પસંદની ભાષા પસંદ કરો",
    changeLanguage = "બદલો",
    signOut = "સાઇન આઉટ"
)

fun appStringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.HINDI -> HindiStrings
    AppLanguage.HINGLISH -> HinglishStrings
    AppLanguage.BENGALI -> BengaliStrings
    AppLanguage.MARATHI -> MarathiStrings
    AppLanguage.TAMIL -> TamilStrings
    AppLanguage.TELUGU -> TeluguStrings
    AppLanguage.GUJARATI -> GujaratiStrings
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }

object LanguagePreferences {
    private const val PREFS = "nb_shop_prefs"
    private const val KEY = "app_language"

    fun load(context: Context): AppLanguage {
        val code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return AppLanguage.fromCode(code)
    }

    fun save(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, language.code)
            .apply()
    }
}

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides appStringsFor(language),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectorSheet(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = BazaarRoyalPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = strings.languageTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.languageSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(312.dp)
            ) {
                items(AppLanguage.entries, key = { it.code }) { lang ->
                    val selected = lang == currentLanguage
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) BazaarMagenta else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectLanguage(lang)
                                onDismiss()
                            }
                            .testTag("lang_option_${lang.code}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = if (selected) BazaarMagenta else MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lang.shortBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) Color.White else BazaarRoyalPurple
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) BazaarMagenta else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = lang.englishName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = BazaarMagenta,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
