package com.ecommerce.shop.config;

import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.*;

@Configuration
public class BootstrapData {
    private static final String U_SHOE_1 = "https://images.unsplash.com/photo-1571008887538-b36bb32f4571?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_2 = "https://images.unsplash.com/photo-1570348272520-acfc923b7dc2?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_3 = "https://images.unsplash.com/photo-1568950199773-9ed5522a2a95?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_4 = "https://images.unsplash.com/photo-1580893172996-6c3dc081d600?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_5 = "https://images.unsplash.com/photo-1628976884719-ced222258733?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_6 = "https://images.unsplash.com/photo-1719759674376-a001dc166cb6?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_7 = "https://images.unsplash.com/photo-1735313477139-ef734fe78fbc?auto=format&fit=crop&w=900&q=85";
    private static final String U_SHOE_8 = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=85";
    private static final String U_FASH_1 = "https://images.unsplash.com/photo-1773235892621-996fbbb80923?auto=format&fit=crop&w=900&q=85";
    private static final String U_FASH_2 = "https://images.unsplash.com/photo-1585424007620-414efae1ba9e?auto=format&fit=crop&w=900&q=85";
    private static final String U_BOOK_1 = "https://images.unsplash.com/photo-1503676382389-4809596d5290?auto=format&fit=crop&w=900&q=85";
    private static final String U_TOTE = "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=85";
    private static final String U_HOME = "https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=900&q=85";
    private static final String U_TECH = "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=900&q=85";
    private static final String U_LAMP = "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=900&q=85";
    private static final String U_BOTTLE = "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=900&q=85";
    private static final String U_INTERIOR = "https://images.unsplash.com/photo-1494438639946-1ebd1d20bf85?auto=format&fit=crop&w=900&q=80";
    private static final String U_LIVING = "https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=1200&q=85";
    private static final String U_DESK = "https://images.unsplash.com/photo-1604964432806-254d07c11f32?auto=format&fit=crop&w=900&q=85";
    private static final String U_LAPTOP = "https://images.unsplash.com/photo-1484788984921-03950022c9ef?auto=format&fit=crop&w=900&q=85";

    private static final Set<String> LEGACY_SHARED_URLS = Set.of(
            U_TOTE, U_HOME, U_TECH, U_LAMP, U_SHOE_8, U_BOTTLE, U_INTERIOR, U_LIVING, U_DESK, U_LAPTOP
    );

    private record SeedCategory(String name, String legacyName, String description) {}
    private record SeedProduct(String name, String description, String price, String discountPrice, String brand, String imageUrl, int stock, String category) {}

    @Bean
    ApplicationRunner seed(
            AccountRepository accounts,
            RoleRepository roles,
            CategoryRepository categories,
            ProductRepository products,
            PasswordEncoder encoder,
            @Value("${app.admin.email}") String adminEmail,
            @Value("${app.admin.password}") String adminPassword,
            @Value("${app.admin.name}") String adminName) {
        return args -> {
            roles.findByName(RoleName.CUSTOMER).orElseGet(() -> roles.save(new Role(RoleName.CUSTOMER)));
            Role admin = roles.findByName(RoleName.ADMIN).orElseGet(() -> roles.save(new Role(RoleName.ADMIN)));
            accounts.findByEmailIgnoreCase(adminEmail).orElseGet(() ->
                    accounts.save(new Account(adminName, adminEmail.toLowerCase(Locale.ROOT), encoder.encode(adminPassword), admin)));

            Map<String, Category> categoryMap = ensureCategories(categories);
            ensureProducts(products, categoryMap);
        };
    }

    private Map<String, Category> ensureCategories(CategoryRepository categories) {
        List<SeedCategory> defs = List.of(
                new SeedCategory("Shoes & Footwear", null, "Nike, Adidas, Puma, Calvin Klein & Zara sneakers, runners, and heels"),
                new SeedCategory("Fashion & Dresses", "Apparel", "H&M, Zara, Mango & Levi's dresses, shirts, denim, and daily wear"),
                new SeedCategory("Electronics & Audio", "Technology", "Apple, Samsung, Sony, Beats & Keychron phones, laptops, and audio"),
                new SeedCategory("Watches & Accessories", null, "Rolex, Longines, IWC, Ray-Ban sunglasses, and signature jewellery"),
                new SeedCategory("Bags & Travel", "Travel", "Prada, Heshe, Wildcraft & Tejas BV handbags, backpacks, and carryalls"),
                new SeedCategory("Home & Living", "Home", "Furniture, lighting, decor accents, and calm interiors"),
                new SeedCategory("Kitchen & Dining", "Kitchen", "Cookware, blenders, glassware, coffee gear, and dining essentials"),
                new SeedCategory("Beauty & Wellness", "Wellness", "Dior, Chanel, Gucci fragrances, skincare, and daily wellness"),
                new SeedCategory("Sports & Everyday", "Everyday", "Cricket, football, tennis gear, insulated bottles, and daily essentials"),
                new SeedCategory("Workspace & Books", "Workspace", "Desk setups, notebooks, studio stands, and creator accessories")
        );
        Map<String, Category> map = new HashMap<>();
        for (SeedCategory def : defs) {
            Optional<Category> existing = categories.findByNameIgnoreCase(def.name());
            if (existing.isEmpty() && def.legacyName() != null) {
                existing = categories.findByNameIgnoreCase(def.legacyName());
            }
            Category cat = existing.map(c -> {
                c.update(def.name(), def.description());
                return categories.save(c);
            }).orElseGet(() -> categories.save(new Category(def.name(), def.description())));
            map.put(def.name(), cat);
        }
        return map;
    }

    private void ensureProducts(ProductRepository products, Map<String, Category> categoryMap) {
        Map<String, Product> existingByName = new HashMap<>();
        for (Product existing : products.findAll()) {
            existingByName.put(existing.getName().trim().toLowerCase(Locale.ROOT), existing);
        }

        List<SeedProduct> catalog = seedCatalog();
        Set<String> targetNames = new HashSet<>();
        List<Product> toSave = new ArrayList<>();

        for (SeedProduct item : catalog) {
            String key = item.name().trim().toLowerCase(Locale.ROOT);
            targetNames.add(key);
            BigDecimal price = new BigDecimal(item.price());
            BigDecimal discount = item.discountPrice() == null ? null : new BigDecimal(item.discountPrice());
            Category category = categoryMap.get(item.category());
            Product existing = existingByName.get(key);

            if (existing == null) {
                toSave.add(new Product(item.name(), item.description(), price, discount, item.brand(), item.imageUrl(), item.stock(), category));
            } else {
                existing.update(item.name(), item.description(), price, discount, item.brand(), item.imageUrl(), existing.getStock(), category, ProductStatus.ACTIVE);
                toSave.add(existing);
            }
        }

        for (Map.Entry<String, Product> entry : existingByName.entrySet()) {
            Product old = entry.getValue();
            if (!targetNames.contains(entry.getKey())
                    && old.getStatus() == ProductStatus.ACTIVE
                    && old.getImageUrl() != null
                    && LEGACY_SHARED_URLS.contains(old.getImageUrl())) {
                old.update(old.getName(), old.getDescription(), old.getPrice(), old.getDiscountPrice(), old.getBrand(), old.getImageUrl(), old.getStock(), old.getCategory(), ProductStatus.INACTIVE);
                toSave.add(old);
            }
        }

        if (!toSave.isEmpty()) {
            products.saveAll(toSave);
        }
    }

    private static String dj(String path) {
        return "https://cdn.dummyjson.com/product-images/" + path + "/1.webp";
    }

    private static List<SeedProduct> seedCatalog() {
        return List.of(
                // 1. Shoes & Footwear (18 unique images)
                new SeedProduct("Nike Air Jordan 1 Retro Red", "Iconic high-top leather basketball sneakers in Chicago red and black.", "12999.00", "10999.00", "Nike", dj("mens-shoes/nike-air-jordan-1-red-and-black"), 24, "Shoes & Footwear"),
                new SeedProduct("Nike Vapor Cleats Pro", "Lightweight molded athletic cleats built for explosive turf traction.", "6499.00", "5499.00", "Nike", dj("mens-shoes/nike-baseball-cleats"), 30, "Shoes & Footwear"),
                new SeedProduct("Puma Future Rider Trainers", "Retro-inspired Puma street runners with Rider Foam cushioning.", "5999.00", "4799.00", "Puma", dj("mens-shoes/puma-future-rider-trainers"), 35, "Shoes & Footwear"),
                new SeedProduct("Adidas Court Low Off-White", "Clean low-profile court sneakers with crimson heel contrast.", "5499.00", "4499.00", "Adidas", dj("mens-shoes/sports-sneakers-off-white-&-red"), 40, "Shoes & Footwear"),
                new SeedProduct("Reebok Classic Leather Red", "Breathable mesh-and-suede everyday trainers in crisp off-white.", "4999.00", null, "Reebok", dj("mens-shoes/sports-sneakers-off-white-red"), 32, "Shoes & Footwear"),
                new SeedProduct("Adidas Ultraboost Cobalt", "Responsive Boost midsole running shoes in electric blue and white.", "11499.00", "9499.00", "Adidas", U_SHOE_1, 22, "Shoes & Footwear"),
                new SeedProduct("Nike Air Zoom Pegasus Grey", "Daily distance running shoes with dual Air Zoom forefoot pods.", "9999.00", "8299.00", "Nike", U_SHOE_2, 28, "Shoes & Footwear"),
                new SeedProduct("Adidas Adizero Runner Pack", "Ultralight marathon racing collection built for speed sessions.", "10499.00", null, "Adidas", U_SHOE_3, 18, "Shoes & Footwear"),
                new SeedProduct("Nike Revolution Road Runner", "Black-and-white monochrome daily trainers with plush foam collar.", "4499.00", "3699.00", "Nike", U_SHOE_4, 45, "Shoes & Footwear"),
                new SeedProduct("Nike React Infinity Orange", "Stability-focused athletic sneakers with sculpted React midsole.", "8999.00", "7499.00", "Nike", U_SHOE_5, 25, "Shoes & Footwear"),
                new SeedProduct("Adidas SolarGlide Neon", "High-visibility neon green road runners with Torsion support.", "8499.00", null, "Adidas", U_SHOE_6, 20, "Shoes & Footwear"),
                new SeedProduct("Nike Dunk Low Multi Edition", "Collector-edition layered leather Nike Dunk street sneakers.", "10999.00", "9299.00", "Nike", U_SHOE_7, 16, "Shoes & Footwear"),
                new SeedProduct("Everyday Sneakers Crimson", "Lightweight low-top crimson runners curated by Tejas BV.", "4299.00", "3499.00", "Nike", U_SHOE_8, 38, "Shoes & Footwear"),
                new SeedProduct("Calvin Klein Pointed Block Heels", "Minimalist patent dress heels with cushioned insole.", "7999.00", "6499.00", "Calvin Klein", dj("womens-shoes/calvin-klein-heel-shoes"), 20, "Shoes & Footwear"),
                new SeedProduct("Zara Dual-Tone Leather Slides", "Soft cushioned black-and-tan everyday flat slides.", "2499.00", "1999.00", "Zara", dj("womens-shoes/black-&-brown-slipper"), 44, "Shoes & Footwear"),
                new SeedProduct("Mango Champagne Party Heels", "Metallic gold evening sandals with slim ankle buckle.", "4599.00", null, "Mango", dj("womens-shoes/golden-shoes-woman"), 26, "Shoes & Footwear"),
                new SeedProduct("H&M Velvet Slip-On Loafers", "Easy-wear cushioned flats for work and weekend errands.", "2299.00", "1899.00", "H&M", dj("womens-shoes/pampi-shoes"), 48, "Shoes & Footwear"),
                new SeedProduct("Zara Scarlet Stiletto Pumps", "Statement red pointed pumps with breathable lining.", "4999.00", null, "Zara", dj("womens-shoes/red-shoes"), 24, "Shoes & Footwear"),

                // 2. Fashion & Dresses (17 unique images)
                new SeedProduct("Zara Midnight Satin Gown", "Floor-length black evening gown with tailored drape and slit.", "6999.00", "5799.00", "Zara", dj("womens-dresses/black-women's-gown"), 22, "Fashion & Dresses"),
                new SeedProduct("Zara Faux-Leather Corset Set", "Structured bodice paired with a flared midi skirt.", "5499.00", "4499.00", "Zara", dj("womens-dresses/corset-leather-with-skirt"), 25, "Fashion & Dresses"),
                new SeedProduct("H&M Black Pleated Skirt Dress", "Fitted ribbed top and flowy A-line black skirt combo.", "3499.00", null, "H&M", dj("womens-dresses/corset-with-black-skirt"), 30, "Fashion & Dresses"),
                new SeedProduct("Mango Polka-Dot Day Dress", "Breezy knee-length crepe wrap dress for brunch and travel.", "3799.00", "2999.00", "Mango", dj("womens-dresses/dress-pea"), 34, "Fashion & Dresses"),
                new SeedProduct("Zara Tailored Crimson Suit", "Double-breasted red-and-black power suit set.", "7999.00", "6599.00", "Zara", dj("womens-dresses/marni-red-&-black-suit"), 18, "Fashion & Dresses"),
                new SeedProduct("H&M Cobalt Tiered Frock", "Soft cotton-viscose blue flared dress with puff sleeves.", "2499.00", "1999.00", "H&M", dj("tops/blue-frock"), 40, "Fashion & Dresses"),
                new SeedProduct("Zara Floral Summer Sundress", "Lightweight breathable linen-blend summer dress.", "2999.00", null, "Zara", dj("tops/girl-summer-dress"), 38, "Fashion & Dresses"),
                new SeedProduct("Mango Charcoal Shift Dress", "Minimalist relaxed-fit grey jersey dress for daily wear.", "2799.00", "2299.00", "Mango", dj("tops/gray-dress"), 32, "Fashion & Dresses"),
                new SeedProduct("H&M Ribbed Mini Skater Dress", "Playful short flare dress in breathable cotton modal.", "1999.00", null, "H&M", dj("tops/short-frock"), 45, "Fashion & Dresses"),
                new SeedProduct("Zara Heritage Tartan Dress", "Classic yarn-dyed tartan check dress with collared neckline.", "3599.00", "2899.00", "Zara", dj("tops/tartan-dress"), 28, "Fashion & Dresses"),
                new SeedProduct("Levi's Indigo Check Overshirt", "Heavyweight brushed cotton blue-and-black check shirt.", "2999.00", "2399.00", "Levi's", dj("mens-shirts/blue-&-black-check-shirt"), 42, "Fashion & Dresses"),
                new SeedProduct("H&M Relaxed Graphic Tee", "240gsm combed cotton boxy fit t-shirt.", "1299.00", "999.00", "H&M", dj("mens-shirts/gigabyte-aorus-men-tshirt"), 60, "Fashion & Dresses"),
                new SeedProduct("Uniqlo Flannel Plaid Shirt", "Soft double-brushed cotton plaid shirt in relaxed cut.", "2499.00", null, "Uniqlo", dj("mens-shirts/man-plaid-shirt"), 44, "Fashion & Dresses"),
                new SeedProduct("Zara Poplin Resort Shirt", "Crisp short-sleeve camp-collar cotton shirt.", "2299.00", "1799.00", "Zara", dj("mens-shirts/man-short-sleeve-shirt"), 46, "Fashion & Dresses"),
                new SeedProduct("Marks & Spencer Twill Check", "Tailored button-down check shirt in pure breathable cotton.", "2699.00", null, "Marks & Spencer", dj("mens-shirts/men-check-shirt"), 36, "Fashion & Dresses"),
                new SeedProduct("Levi's Trucker Denim & Hoodie", "12oz selvedge indigo jacket layered with fleece hood.", "5499.00", "4599.00", "Levi's", U_FASH_1, 24, "Fashion & Dresses"),
                new SeedProduct("Tejas BV Vintage Denim Jacket", "Washed indigo workwear denim jacket curated by Tejas BV.", "4299.00", null, "Tejas BV", U_FASH_2, 28, "Fashion & Dresses"),

                // 3. Electronics & Audio (25 unique images)
                new SeedProduct("Apple iPhone 13 Pro 256GB", "6.1-inch ProMotion OLED smartphone with triple pro camera.", "89999.00", "79999.00", "Apple", dj("smartphones/iphone-13-pro"), 14, "Electronics & Audio"),
                new SeedProduct("Apple iPhone X Silver 64GB", "Edge-to-edge Super Retina OLED display with Face ID.", "34999.00", "29999.00", "Apple", dj("smartphones/iphone-x"), 16, "Electronics & Audio"),
                new SeedProduct("Apple iPhone 6 Classic", "Compact brushed-aluminum smartphone.", "14999.00", null, "Apple", dj("smartphones/iphone-6"), 18, "Electronics & Audio"),
                new SeedProduct("Apple iPhone 5s Space Grey", "Classic compact smartphone with Touch ID.", "11999.00", null, "Apple", dj("smartphones/iphone-5s"), 15, "Electronics & Audio"),
                new SeedProduct("Samsung Galaxy S10 Prism", "Dynamic AMOLED Infinity-O display with ultrasonic fingerprint.", "38999.00", "33999.00", "Samsung", dj("smartphones/samsung-galaxy-s10"), 20, "Electronics & Audio"),
                new SeedProduct("Samsung Galaxy S8 Midnight", "Curved bezel-less Quad HD+ Super AMOLED smartphone.", "24999.00", null, "Samsung", dj("smartphones/samsung-galaxy-s8"), 22, "Electronics & Audio"),
                new SeedProduct("Samsung Galaxy S7 Edge", "Water-resistant dual-pixel camera smartphone.", "18999.00", null, "Samsung", dj("smartphones/samsung-galaxy-s7"), 19, "Electronics & Audio"),
                new SeedProduct("Oppo F19 Pro+ 5G", "Ultra-slim 5G smartphone with 50W Flash Charge.", "21999.00", "18999.00", "Oppo", dj("smartphones/oppo-f19-pro-plus"), 28, "Electronics & Audio"),
                new SeedProduct("Oppo A57 Glowing Black", "5000mAh all-day battery smartphone with stereo speakers.", "13999.00", null, "Oppo", dj("smartphones/oppo-a57"), 35, "Electronics & Audio"),
                new SeedProduct("Oppo K1 AMOLED Edition", "In-display fingerprint smartphone with 25MP selfie camera.", "15999.00", null, "Oppo", dj("smartphones/oppo-k1"), 25, "Electronics & Audio"),
                new SeedProduct("Realme XT 64MP Quad Cam", "Snapdragon 712 smartphone with 64MP ultra-clear lens.", "16999.00", "14499.00", "Realme", dj("smartphones/realme-xt"), 30, "Electronics & Audio"),
                new SeedProduct("Realme X Pop-Up Edition", "Full-view notchless AMOLED screen with motorized selfie cam.", "17999.00", null, "Realme", dj("smartphones/realme-x"), 24, "Electronics & Audio"),
                new SeedProduct("Realme C35 Glowing Green", "50MP AI triple camera smartphone with sleek flat frame.", "11999.00", "10499.00", "Realme", dj("smartphones/realme-c35"), 40, "Electronics & Audio"),
                new SeedProduct("Vivo X21 Ultra Slim", "Super AMOLED display phone with dual-pixel portrait lens.", "19999.00", null, "Vivo", dj("smartphones/vivo-x21"), 22, "Electronics & Audio"),
                new SeedProduct("Vivo S1 Skyline Blue", "4500mAh battery smartphone with 32MP front camera.", "15499.00", null, "Vivo", dj("smartphones/vivo-s1"), 26, "Electronics & Audio"),
                new SeedProduct("Vivo V9 Velvet Black", "FullView notch display smartphone for crisp media streaming.", "13499.00", null, "Vivo", dj("smartphones/vivo-v9"), 24, "Electronics & Audio"),
                new SeedProduct("Apple AirPods Max Silver", "High-fidelity spatial audio over-ear headphones with ANC.", "59900.00", "52900.00", "Apple", dj("mobile-accessories/apple-airpods-max-silver"), 16, "Electronics & Audio"),
                new SeedProduct("Apple AirPods Wireless", "Effortless Bluetooth earbuds with spatial audio and charging case.", "14900.00", "12499.00", "Apple", dj("mobile-accessories/apple-airpods"), 38, "Electronics & Audio"),
                new SeedProduct("Beats Flex Wireless Earphones", "Magnetic neckband earbuds with 12-hour battery and Apple W1 chip.", "5999.00", "4699.00", "Beats", dj("mobile-accessories/beats-flex-wireless-earphones"), 42, "Electronics & Audio"),
                new SeedProduct("Apple HomePod Mini Grey", "360-degree room-filling smart speaker with Siri.", "9900.00", null, "Apple", dj("mobile-accessories/apple-homepod-mini-cosmic-grey"), 26, "Electronics & Audio"),
                new SeedProduct("Amazon Echo Plus Smart Hub", "Built-in Zigbee smart home hub with Dolby-tuned speaker.", "8999.00", "6999.00", "Amazon", dj("mobile-accessories/amazon-echo-plus"), 30, "Electronics & Audio"),
                new SeedProduct("Apple MagSafe Battery Pack", "Snap-on magnetic wireless battery pack for iPhone.", "8999.00", null, "Apple", dj("mobile-accessories/apple-magsafe-battery-pack"), 34, "Electronics & Audio"),
                new SeedProduct("Apple AirPower Charging Mat", "Multi-device Qi wireless charging mat for phone and earbuds.", "6499.00", "5299.00", "Apple", dj("mobile-accessories/apple-airpower-wireless-charger"), 28, "Electronics & Audio"),
                new SeedProduct("Apple 20W USB-C Fast Charger", "Compact PD wall adapter for rapid phone and tablet charging.", "1900.00", null, "Apple", dj("mobile-accessories/apple-iphone-charger"), 80, "Electronics & Audio"),
                new SeedProduct("North Audio Studio Headphones", "Warm acoustic over-ear headphones curated by Tejas BV.", "6499.00", "5499.00", "North Audio", U_TECH, 25, "Electronics & Audio"),

                // 4. Watches & Accessories (19 unique images)
                new SeedProduct("Rolex Submariner Oystersteel", "Iconic waterproof diver watch with ceramic Cerachrom bezel.", "149999.00", null, "Rolex", dj("mens-watches/rolex-submariner-watch"), 6, "Watches & Accessories"),
                new SeedProduct("Rolex Datejust Two-Tone", "Classic fluted-bezel chronometer dress watch with Jubilee bracelet.", "134999.00", "124999.00", "Rolex", dj("mens-watches/rolex-datejust"), 8, "Watches & Accessories"),
                new SeedProduct("Rolex Cellini Moonphase", "White lacquer dial dress timepiece with astronomical moonphase.", "139999.00", null, "Rolex", dj("mens-watches/rolex-cellini-moonphase"), 5, "Watches & Accessories"),
                new SeedProduct("Rolex Cellini Date Black Dial", "Guilloché black dial automatic dress watch in leather strap.", "129999.00", null, "Rolex", dj("mens-watches/rolex-cellini-date-black-dial"), 7, "Watches & Accessories"),
                new SeedProduct("Longines Master Chronograph", "Swiss automatic mechanical watch with blue steel hands.", "74999.00", "66999.00", "Longines", dj("mens-watches/longines-master-collection"), 10, "Watches & Accessories"),
                new SeedProduct("Fossil Heritage Leather Watch", "Minimalist brown genuine leather strap quartz wristwatch.", "8999.00", "7499.00", "Fossil", dj("mens-watches/brown-leather-belt-watch"), 28, "Watches & Accessories"),
                new SeedProduct("IWC Ingenieur Steel Edition", "Brushed stainless steel integrated-bracelet automatic watch.", "84999.00", null, "IWC", dj("womens-watches/iwc-ingenieur-automatic-steel"), 8, "Watches & Accessories"),
                new SeedProduct("Rolex Datejust Women Pearl", "Elegant 31mm mother-of-pearl dial automatic timepiece.", "119999.00", null, "Rolex", dj("womens-watches/rolex-datejust-women"), 6, "Watches & Accessories"),
                new SeedProduct("Rolex Cellini Women Rose", "Refined slim leather-strap evening watch.", "114999.00", null, "Rolex", dj("womens-watches/rolex-cellini-moonphase"), 6, "Watches & Accessories"),
                new SeedProduct("Titan Raga Champagne Gold", "Slim gold-tone mesh bracelet dress watch for women.", "6499.00", "5299.00", "Titan", dj("womens-watches/watch-gold-for-women"), 32, "Watches & Accessories"),
                new SeedProduct("Casio Sheen Minimal Wristwatch", "Everyday stainless steel analog watch with sapphire glass.", "5499.00", null, "Casio", dj("womens-watches/women's-wrist-watch"), 35, "Watches & Accessories"),
                new SeedProduct("Ray-Ban Wayfarer Matte Black", "Polarized UV400 acetate sunglasses with classic silhouette.", "7499.00", "6299.00", "Ray-Ban", dj("sunglasses/black-sun-glasses"), 36, "Watches & Accessories"),
                new SeedProduct("Ray-Ban Classic Tortoise Shades", "Timeless polarized driving sunglasses with anti-glare tint.", "6999.00", null, "Ray-Ban", dj("sunglasses/classic-sun-glasses"), 30, "Watches & Accessories"),
                new SeedProduct("Oakley Frogskins Green Frame", "Lightweight sport-lifestyle sunglasses with Prizm lenses.", "5999.00", "4999.00", "Oakley", dj("sunglasses/green-and-black-glasses"), 34, "Watches & Accessories"),
                new SeedProduct("Zara Retro Tinted Party Shades", "Statement geometric frame sunglasses for sunny weekends.", "1799.00", null, "Zara", dj("sunglasses/party-glasses"), 45, "Watches & Accessories"),
                new SeedProduct("Polaroid Aviator Metal Shades", "Slim metal-frame UV400 polarized aviator sunglasses.", "3499.00", "2799.00", "Polaroid", dj("sunglasses/sunglasses"), 40, "Watches & Accessories"),
                new SeedProduct("Zara Emerald Crystal Earrings", "Faceted green crystal drop earrings for festive evenings.", "1499.00", null, "Zara", dj("womens-jewellery/green-crystal-earring"), 44, "Watches & Accessories"),
                new SeedProduct("Fabindia Oval Stone Studs", "Handcrafted brass-framed green stone oval earrings.", "1199.00", "949.00", "Fabindia", dj("womens-jewellery/green-oval-earring"), 50, "Watches & Accessories"),
                new SeedProduct("Mango Botanical Drop Earrings", "Sculpted tropical leaf statement earrings in warm gold tone.", "1399.00", null, "Mango", dj("womens-jewellery/tropical-earring"), 42, "Watches & Accessories"),

                // 5. Bags & Travel (7 unique images)
                new SeedProduct("Prada Galleria Leather Bag", "Structured Saffiano calf-leather top-handle designer tote.", "42999.00", "37999.00", "Prada", dj("womens-bags/prada-women-bag"), 10, "Bags & Travel"),
                new SeedProduct("Zara Cobalt Structured Tote", "Crisp pebbled faux-leather shoulder tote with zip compartment.", "3499.00", "2899.00", "Zara", dj("womens-bags/blue-women's-handbag"), 32, "Bags & Travel"),
                new SeedProduct("Heshe Genuine Leather Satchel", "Vegetable-tanned everyday crossbody and shoulder leather bag.", "5499.00", null, "Heshe", dj("womens-bags/heshe-women's-leather-bag"), 26, "Bags & Travel"),
                new SeedProduct("H&M Minimalist City Backpack", "Clean ivory commuter backpack sized for 14-inch laptops.", "2999.00", "2499.00", "H&M", dj("womens-bags/white-faux-leather-backpack"), 38, "Bags & Travel"),
                new SeedProduct("Mango Classic Black Handbag", "Everyday structured black handbag with detachable strap.", "3999.00", null, "Mango", dj("womens-bags/women-handbag-black"), 30, "Bags & Travel"),
                new SeedProduct("Everyday Canvas Tote", "Sturdy 16oz cotton canvas carryall curated by Tejas BV.", "1499.00", "1199.00", "Tejas BV", U_TOTE, 54, "Bags & Travel"),
                new SeedProduct("Tejas BV Cabin Travel Edit", "Curated weekender essentials set for short-haul flights.", "6999.00", "5999.00", "Tejas BV", U_INTERIOR, 20, "Bags & Travel"),

                // 6. Home & Living (14 unique images)
                new SeedProduct("IKEA Annibale King Bed Frame", "Upholstered solid-wood platform bed in warm oatmeal linen.", "34999.00", "29999.00", "IKEA", dj("furniture/annibale-colombo-bed"), 10, "Home & Living"),
                new SeedProduct("West Elm 3-Seater Lounge Sofa", "Deep-cushioned modern living room sofa in tailored weave.", "44999.00", "38999.00", "West Elm", dj("furniture/annibale-colombo-sofa"), 8, "Home & Living"),
                new SeedProduct("Fabindia Cherry Bedside Table", "Hand-finished African cherry nightstand with soft-close drawer.", "9999.00", null, "Fabindia", dj("furniture/bedside-table-african-cherry"), 16, "Home & Living"),
                new SeedProduct("Knoll Ergonomic Study Chair", "Sculpted upholstered task chair for home offices.", "18999.00", "15999.00", "Knoll", dj("furniture/knoll-saarinen-executive-conference-chair"), 14, "Home & Living"),
                new SeedProduct("Teakwood Vanity Mirror Console", "Solid wood bathroom and dressing console with framed mirror.", "15999.00", null, "Hearth", dj("furniture/wooden-bathroom-sink-with-mirror"), 12, "Home & Living"),
                new SeedProduct("Chumbak Woven Hanging Swing", "Cotton-rope indoor balcony swing chair with soft cushion.", "3999.00", "3299.00", "Chumbak", dj("home-decoration/decoration-swing"), 22, "Home & Living"),
                new SeedProduct("Wooden Collage Photo Frame", "Multi-photo memory frame for living room gallery walls.", "1499.00", null, "Hearth", dj("home-decoration/family-tree-photo-frame"), 40, "Home & Living"),
                new SeedProduct("Indoor Potted Botanical Set", "Realistic low-maintenance tabletop greens in stoneware pot.", "1299.00", "999.00", "IKEA", dj("home-decoration/house-showpiece-plant"), 48, "Home & Living"),
                new SeedProduct("Fluted Ceramic Planter Pot", "Matte glazed indoor planter with bamboo drainage tray.", "899.00", null, "Hearth", dj("home-decoration/plant-pot"), 52, "Home & Living"),
                new SeedProduct("Philips Linen Table Lamp", "Warm diffused bedside lamp with turned wood base.", "2499.00", "1999.00", "Philips", dj("home-decoration/table-lamp"), 34, "Home & Living"),
                new SeedProduct("Soft Knit Throw", "Textured handloomed cotton throw for sofa and reading chair.", "2999.00", null, "Hearth", U_HOME, 26, "Home & Living"),
                new SeedProduct("Ceramic Desk Lamp", "Adjustable warm studio lamp curated by Tejas BV.", "3899.00", null, "Tejas BV", U_LAMP, 20, "Home & Living"),
                new SeedProduct("Tejas BV Living Room Set", "Handpicked natural textures and accent pieces for calm rooms.", "4999.00", "4299.00", "Tejas BV", U_LIVING, 18, "Home & Living"),
                new SeedProduct("Apple Watch Series 4 Gold", "Gold aluminum GPS smartwatch with heart-rate sensor and Milanese loop.", "28999.00", "24999.00", "Apple", dj("mobile-accessories/apple-watch-series-4-gold"), 18, "Watches & Accessories"),

                // 7. Kitchen & Dining (32 unique images)
                new SeedProduct("Prestige Carbon Steel Wok", "Fast-heating flat-bottom stir-fry wok with wooden handle.", "2199.00", "1799.00", "Prestige", dj("kitchen-accessories/carbon-steel-wok"), 34, "Kitchen & Dining"),
                new SeedProduct("Philips Daily Power Blender", "750W smoothie and spice grinder with unbreakable jar.", "3999.00", "3299.00", "Philips", dj("kitchen-accessories/boxed-blender"), 26, "Kitchen & Dining"),
                new SeedProduct("Borosil Hand Immersion Blender", "Stainless steel soup and batter hand blender with whisk.", "2499.00", null, "Borosil", dj("kitchen-accessories/hand-blender"), 32, "Kitchen & Dining"),
                new SeedProduct("Prestige Electric Induction Stove", "Touch-control 2000W single-burner portable cooktop.", "3499.00", "2899.00", "Prestige", dj("kitchen-accessories/electric-stove"), 24, "Kitchen & Dining"),
                new SeedProduct("Samsung Solo Microwave 23L", "Ceramic-enamel cavity microwave oven for quick reheating.", "8499.00", "7299.00", "Samsung", dj("kitchen-accessories/microwave-oven"), 14, "Kitchen & Dining"),
                new SeedProduct("Le Creuset Steel Stockpot", "Tri-ply stainless 4L pot with tempered glass steam lid.", "3299.00", null, "Le Creuset", dj("kitchen-accessories/silver-pot-with-glass-cap"), 28, "Kitchen & Dining"),
                new SeedProduct("Prestige Non-Stick Fry Pan", "Hard-anodized 26cm everyday skillet with cool-touch handle.", "1699.00", "1399.00", "Prestige", dj("kitchen-accessories/pan"), 42, "Kitchen & Dining"),
                new SeedProduct("Milton Insulated Bento Box", "3-compartment stainless steel leakproof tiffin box.", "1199.00", "949.00", "Milton", dj("kitchen-accessories/lunch-box"), 56, "Kitchen & Dining"),
                new SeedProduct("Tejas BV Bamboo Spatula Set", "Sustainably harvested bamboo cooking turner for non-stick pans.", "399.00", null, "Tejas BV", dj("kitchen-accessories/bamboo-spatula"), 70, "Kitchen & Dining"),
                new SeedProduct("Matte Black Aluminium Tumbler", "Lightweight anodized 450ml mug for camping and studio coffee.", "599.00", null, "Stanley", dj("kitchen-accessories/black-aluminium-cup"), 58, "Kitchen & Dining"),
                new SeedProduct("Silicone Balloon Whisk", "Non-scratch heat-resistant kitchen whisk.", "349.00", null, "Borosil", dj("kitchen-accessories/black-whisk"), 65, "Kitchen & Dining"),
                new SeedProduct("Seasoned Hardwood Chopping Board", "Thick reversible kitchen cutting board with juice channel.", "1299.00", "999.00", "Hearth", dj("kitchen-accessories/chopping-board"), 44, "Kitchen & Dining"),
                new SeedProduct("Manual Citrus Juicer Press", "Handheld lemon and lime squeezer for fresh dressings.", "449.00", null, "Prestige", dj("kitchen-accessories/citrus-squeezer-yellow"), 60, "Kitchen & Dining"),
                new SeedProduct("Stainless Wire Egg Slicer", "Precision multi-wire slicer for salads and garnishes.", "399.00", null, "Borosil", dj("kitchen-accessories/egg-slicer"), 52, "Kitchen & Dining"),
                new SeedProduct("Fine Mesh Tea & Broth Strainer", "Double-weave stainless steel tea and cocktail strainer.", "499.00", null, "Veda Craft", dj("kitchen-accessories/fine-mesh-strainer"), 64, "Kitchen & Dining"),
                new SeedProduct("Brushed Steel Table Fork Set", "Set of six heavy-gauge 18/10 stainless dinner forks.", "799.00", null, "Tejas BV", dj("kitchen-accessories/fork"), 50, "Kitchen & Dining"),
                new SeedProduct("Borosil Crystal Water Glass Set", "Set of four clear lead-free everyday drinking tumblers.", "899.00", "749.00", "Borosil", dj("kitchen-accessories/glass"), 48, "Kitchen & Dining"),
                new SeedProduct("Four-Sided Box Grater Matte", "Sharp stainless steel cheese and ginger grater.", "549.00", null, "Prestige", dj("kitchen-accessories/grater-black"), 55, "Kitchen & Dining"),
                new SeedProduct("Flexible Silicone Ice Tray", "12-cube easy-release freezer tray with spill-proof lid.", "349.00", null, "Milton", dj("kitchen-accessories/ice-cube-tray"), 72, "Kitchen & Dining"),
                new SeedProduct("Stainless Steel Flour Sieve", "20cm fine-mesh baking sifter with hanging loop.", "449.00", null, "Prestige", dj("kitchen-accessories/kitchen-sieve"), 54, "Kitchen & Dining"),
                new SeedProduct("Forged Chef Utility Knife", "Balanced high-carbon stainless kitchen knife.", "1499.00", "1199.00", "Prestige", dj("kitchen-accessories/knife"), 38, "Kitchen & Dining"),
                new SeedProduct("Beechwood Mug Tree Holder", "6-hook countertop stand for ceramic coffee mugs.", "799.00", null, "Hearth", dj("kitchen-accessories/mug-tree-stand"), 40, "Kitchen & Dining"),
                new SeedProduct("Stoneware Dinner Plate", "Minimalist 10.5-inch matte porcelain dinner plate.", "699.00", null, "Tejas BV", dj("kitchen-accessories/plate"), 62, "Kitchen & Dining"),
                new SeedProduct("Silicone-Tipped Locking Tongs", "12-inch stainless grill and salad serving tongs.", "499.00", null, "Prestige", dj("kitchen-accessories/red-tongs"), 58, "Kitchen & Dining"),
                new SeedProduct("Stainless Slotted Turner", "Thin-edge spatula for flipping dosas, pancakes, and cutlets.", "449.00", null, "Prestige", dj("kitchen-accessories/slotted-turner"), 60, "Kitchen & Dining"),
                new SeedProduct("Rotating 12-Jar Spice Rack", "Countertop stainless spice carousel with glass jars.", "1899.00", "1499.00", "Borosil", dj("kitchen-accessories/spice-rack"), 30, "Kitchen & Dining"),
                new SeedProduct("Mirror-Finish Soup Spoon Set", "Six balanced stainless steel dining spoons.", "749.00", null, "Tejas BV", dj("kitchen-accessories/spoon"), 55, "Kitchen & Dining"),
                new SeedProduct("Melamine Tea Serving Tray", "Lightweight matte serving tray with raised handles.", "699.00", null, "Hearth", dj("kitchen-accessories/tray"), 46, "Kitchen & Dining"),
                new SeedProduct("Sheesham Wood Rolling Pin", "Smooth-turned belan rolling pin for rotis and pastry.", "499.00", null, "Veda Craft", dj("kitchen-accessories/wooden-rolling-pin"), 64, "Kitchen & Dining"),
                new SeedProduct("Swivel-Blade Vegetable Peeler", "Ergonomic soft-grip julienne and skin peeler.", "299.00", null, "Prestige", dj("kitchen-accessories/yellow-peeler"), 78, "Kitchen & Dining"),
                new SeedProduct("Nescafe Classic Roast Jar 200g", "Rich freeze-dried instant espresso blend.", "599.00", null, "Nescafe", dj("groceries/nescafe-coffee"), 65, "Kitchen & Dining"),
                new SeedProduct("Pure Himalayan Multiflora Honey", "Raw unfiltered wildflower honey in glass jar (500g).", "499.00", "429.00", "Forest Essentials", dj("groceries/honey-jar"), 58, "Kitchen & Dining"),

                // 8. Beauty & Wellness (14 unique images)
                new SeedProduct("Dior J'adore Eau de Parfum", "Luminous floral bouquet fragrance in signature amphora bottle.", "9499.00", "8299.00", "Dior", dj("fragrances/dior-j'adore"), 18, "Beauty & Wellness"),
                new SeedProduct("Chanel Coco Noir Parfum", "Warm oriental-floral evening fragrance with bergamot and patchouli.", "11499.00", null, "Chanel", dj("fragrances/chanel-coco-noir-eau-de"), 14, "Beauty & Wellness"),
                new SeedProduct("Gucci Bloom Eau de Parfum", "Rich white-floral tuberose and jasmine signature scent.", "8999.00", "7699.00", "Gucci", dj("fragrances/gucci-bloom-eau-de"), 20, "Beauty & Wellness"),
                new SeedProduct("Calvin Klein CK One EDT 100ml", "Iconic crisp citrus-green tea unisex everyday fragrance.", "4499.00", "3699.00", "Calvin Klein", dj("fragrances/calvin-klein-ck-one"), 34, "Beauty & Wellness"),
                new SeedProduct("Dolce & Gabbana Shine EDP", "Sunlit mango, jasmine, and white woods summer scent.", "7499.00", null, "Dolce & Gabbana", dj("fragrances/dolce-shine-eau-de"), 22, "Beauty & Wellness"),
                new SeedProduct("Essence Lash Princess Mascara", "Sculpted false-lash volume mascara with conic fiber brush.", "499.00", "399.00", "Essence", dj("beauty/essence-mascara-lash-princess"), 60, "Beauty & Wellness"),
                new SeedProduct("Velvet 12-Shade Eye Palette", "Matte and shimmer neutral eyeshadow palette with mirror.", "1299.00", "999.00", "Minimalist", dj("beauty/eyeshadow-palette-with-mirror"), 42, "Beauty & Wellness"),
                new SeedProduct("Silk Translucent Setting Powder", "Weightless oil-control loose finishing powder.", "899.00", null, "Minimalist", dj("beauty/powder-canister"), 48, "Beauty & Wellness"),
                new SeedProduct("Chic Satin Matte Red Lipstick", "Long-wear hydrating crimson lip colour.", "799.00", "649.00", "Zara", dj("beauty/red-lipstick"), 52, "Beauty & Wellness"),
                new SeedProduct("Gloss Gel Nail Lacquer", "Chip-resistant high-shine classic red nail polish.", "399.00", null, "Zara", dj("beauty/red-nail-polish"), 64, "Beauty & Wellness"),
                new SeedProduct("Olay Shea Butter Body Wash", "Ultra-moisture creamy body cleanser for dry skin.", "649.00", "549.00", "Olay", dj("skin-care/olay-ultra-moisture-shea-butter-body-wash"), 50, "Beauty & Wellness"),
                new SeedProduct("Attitude Botanical Hand Wash", "Plant-based olive leaf gentle foaming hand cleanser.", "549.00", null, "Forest Essentials", dj("skin-care/attitude-super-leaves-hand-soap"), 56, "Beauty & Wellness"),
                new SeedProduct("Vaseline Intensive Care Lotion", "Fast-absorbing non-greasy daily face and body moisturizer.", "449.00", null, "Vaseline", dj("skin-care/vaseline-men-body-and-face-lotion"), 62, "Beauty & Wellness"),
                new SeedProduct("Whey Isolate Nutrition 1kg", "Clean grass-fed chocolate protein blend for daily recovery.", "2499.00", "2099.00", "Minimalist", dj("groceries/protein-powder"), 36, "Beauty & Wellness"),

                // 9. Sports & Everyday (18 unique images)
                new SeedProduct("SG Kashmir Willow Cricket Bat", "Full-size balanced sweet-spot cricket bat with anti-scuff sheet.", "2499.00", "1999.00", "SG", dj("sports-accessories/cricket-bat"), 32, "Sports & Everyday"),
                new SeedProduct("Kookaburra Match Cricket Ball", "Hand-stitched 4-piece alum-tanned leather cricket ball.", "899.00", null, "Kookaburra", dj("sports-accessories/cricket-ball"), 48, "Sports & Everyday"),
                new SeedProduct("DSC Pro Titanium Cricket Helmet", "Impact-resistant matte grille helmet with sweat-wicking liner.", "1999.00", "1699.00", "DSC", dj("sports-accessories/cricket-helmet"), 28, "Sports & Everyday"),
                new SeedProduct("Hardwood Match Cricket Wicket", "Regulation 3-stump wooden wicket set with bails and carry bag.", "1199.00", null, "SG", dj("sports-accessories/cricket-wicket"), 30, "Sports & Everyday"),
                new SeedProduct("Adidas Match Pro Football", "Thermally bonded seamless FIFA-quality size 5 soccer ball.", "2299.00", "1899.00", "Adidas", dj("sports-accessories/football"), 40, "Sports & Everyday"),
                new SeedProduct("Spalding Street Grip Basketball", "Deep-channel composite leather indoor/outdoor size 7 ball.", "1799.00", "1499.00", "Spalding", dj("sports-accessories/basketball"), 36, "Sports & Everyday"),
                new SeedProduct("Pro Steel Basketball Hoop Rim", "Heavy-duty powder-coated wall-mount rim with nylon net.", "2499.00", null, "Spalding", dj("sports-accessories/basketball-rim"), 20, "Sports & Everyday"),
                new SeedProduct("Wilson Graphite Tennis Racket", "Lightweight 280g pre-strung frame for clean baseline power.", "4499.00", "3799.00", "Wilson", dj("sports-accessories/tennis-racket"), 24, "Sports & Everyday"),
                new SeedProduct("Wilson US Open Tennis Balls", "Pressurized 3-ball tournament felt can for all courts.", "549.00", null, "Wilson", dj("sports-accessories/tennis-ball"), 75, "Sports & Everyday"),
                new SeedProduct("Yonex Feather Shuttlecock Tube", "12-pack tournament goose-feather badminton shuttles.", "1499.00", "1249.00", "Yonex", dj("sports-accessories/feather-shuttlecock"), 45, "Sports & Everyday"),
                new SeedProduct("Mikasa Soft-Touch Volleyball", "8-panel laminated synthetic leather court volleyball.", "1599.00", null, "Mikasa", dj("sports-accessories/volleyball"), 34, "Sports & Everyday"),
                new SeedProduct("Wilson Composite American Football", "High-grip pebble leather gridiron ball for training.", "1699.00", null, "Wilson", dj("sports-accessories/american-football"), 26, "Sports & Everyday"),
                new SeedProduct("Rawlings Leather Baseball", "Official cork-and-rubber center stitched practice ball.", "499.00", null, "Rawlings", dj("sports-accessories/baseball-ball"), 50, "Sports & Everyday"),
                new SeedProduct("Rawlings Fielder Glove", "Pre-oiled full-grain leather catchers mitt.", "2899.00", "2399.00", "Rawlings", dj("sports-accessories/baseball-glove"), 22, "Sports & Everyday"),
                new SeedProduct("Alloy 32-inch Baseball Bat", "Balanced one-piece anodized aluminum training bat.", "2199.00", null, "Rawlings", dj("sports-accessories/metal-baseball-bat"), 25, "Sports & Everyday"),
                new SeedProduct("Callaway Tour Golf Ball Pack", "Low-spin 3-piece distance golf balls (box of 12).", "1999.00", null, "Callaway", dj("sports-accessories/golf-ball"), 32, "Sports & Everyday"),
                new SeedProduct("Callaway Steel 7-Iron Club", "Perimeter-weighted stainless steel forgiving golf iron.", "5499.00", "4699.00", "Callaway", dj("sports-accessories/iron-golf"), 16, "Sports & Everyday"),
                new SeedProduct("Insulated Bottle", "Double-wall stainless steel bottle keeping drinks cold 24h.", "1299.00", null, "Tejas BV", U_BOTTLE, 64, "Sports & Everyday"),

                // 10. Workspace & Books (14 unique images)
                new SeedProduct("Apple MacBook Pro 14 M-Series", "Liquid Retina XDR 14-inch pro workstation in Space Grey.", "159900.00", "149900.00", "Apple", dj("laptops/apple-macbook-pro-14-inch-space-grey"), 10, "Workspace & Books"),
                new SeedProduct("Dell XPS 13 9300 Ultrabook", "InfinityEdge 13.4-inch CNC aluminum productivity laptop.", "98999.00", "89999.00", "Dell", dj("laptops/new-dell-xps-13-9300-laptop"), 12, "Workspace & Books"),
                new SeedProduct("Asus Zenbook Pro Dual Screen", "4K OLED creator laptop with secondary ScreenPad Plus.", "134999.00", null, "Asus", dj("laptops/asus-zenbook-pro-dual-screen-laptop"), 8, "Workspace & Books"),
                new SeedProduct("Lenovo Yoga 920 Convertible", "360-degree watchband-hinge 2-in-1 touchscreen laptop.", "79999.00", "71999.00", "Lenovo", dj("laptops/lenovo-yoga-920"), 14, "Workspace & Books"),
                new SeedProduct("Huawei MateBook X Pro", "3K FullView ultra-thin productivity laptop.", "84999.00", null, "Huawei", dj("laptops/huawei-matebook-x-pro"), 11, "Workspace & Books"),
                new SeedProduct("Apple iPad Mini Starlight", "8.3-inch Liquid Retina pocketable tablet with Apple Pencil support.", "46900.00", "43900.00", "Apple", dj("tablets/ipad-mini-2021-starlight"), 18, "Workspace & Books"),
                new SeedProduct("Samsung Galaxy Tab S8 Plus", "12.4-inch 120Hz sAMOLED tablet with S-Pen included.", "68999.00", "61999.00", "Samsung", dj("tablets/samsung-galaxy-tab-s8-plus-grey"), 15, "Workspace & Books"),
                new SeedProduct("Samsung Galaxy Tab A White", "Lightweight study and reading tablet with long battery life.", "19999.00", null, "Samsung", dj("tablets/samsung-galaxy-tab-white"), 24, "Workspace & Books"),
                new SeedProduct("Keychron Mechanical Desk Setup", "Wireless mechanical keyboard and ceramic studio mug bundle.", "7499.00", "6499.00", "Keychron", U_DESK, 24, "Workspace & Books"),
                new SeedProduct("Tejas BV Minimal Laptop Desk Kit", "Clean productivity desk essentials curated by Tejas BV.", "3499.00", "2899.00", "Tejas BV", U_LAPTOP, 30, "Workspace & Books"),
                new SeedProduct("Moleskine Hardcover Study Set", "Thread-bound 120gsm notebooks and reference set.", "1499.00", "1199.00", "Moleskine", U_BOOK_1, 46, "Workspace & Books"),
                new SeedProduct("Apple MagSafe Silicone Plum Case", "Microfiber-lined soft-touch protective phone case.", "2999.00", null, "Apple", dj("mobile-accessories/iphone-12-silicone-case-with-magsafe-plum"), 48, "Workspace & Books"),
                new SeedProduct("Ring Light Creator Desk Stand", "Dimmable bi-color desk ring light with phone clamp.", "1899.00", "1499.00", "Tejas BV", dj("mobile-accessories/selfie-lamp-with-iphone"), 36, "Workspace & Books"),
                new SeedProduct("Aluminum Studio Camera Tripod", "Height-adjustable heavy-duty studio pedestal stand.", "3299.00", null, "ProVision", dj("mobile-accessories/tv-studio-camera-pedestal"), 22, "Workspace & Books")
        );
    }
}
