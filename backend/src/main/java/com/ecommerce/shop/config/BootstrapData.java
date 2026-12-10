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
    private static final String IMG_TOTE = "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_HOME = "https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_TECH = "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_LAMP = "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_SHOE = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_BOTTLE = "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_INTERIOR = "https://images.unsplash.com/photo-1494438639946-1ebd1d20bf85?auto=format&fit=crop&w=900&q=80";
    private static final String IMG_LIVING = "https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=1200&q=85";
    private static final String IMG_DESK = "https://images.unsplash.com/photo-1604964432806-254d07c11f32?auto=format&fit=crop&w=900&q=85";
    private static final String IMG_LAPTOP = "https://images.unsplash.com/photo-1484788984921-03950022c9ef?auto=format&fit=crop&w=900&q=85";

    private record SeedCategory(String name, String description) {}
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
                new SeedCategory("Everyday", "Useful essentials curated by Tejas BV for daily routines"),
                new SeedCategory("Technology", "Thoughtful tech for focused work and quiet living"),
                new SeedCategory("Home", "Warm textiles, lighting, and tactile objects for your space"),
                new SeedCategory("Kitchen", "Timeless cookware, coffee gear, and stoneware"),
                new SeedCategory("Workspace", "Desk tools, notebooks, and stationery built to last"),
                new SeedCategory("Apparel", "Relaxed, breathable silhouettes in natural fabrics"),
                new SeedCategory("Wellness", "Restorative rituals and mindful care for everyday balance"),
                new SeedCategory("Travel", "Durable companions for short commutes and long journeys")
        );
        Map<String, Category> map = new HashMap<>();
        for (SeedCategory def : defs) {
            Category cat = categories.findByNameIgnoreCase(def.name())
                    .orElseGet(() -> categories.save(new Category(def.name(), def.description())));
            map.put(def.name(), cat);
        }
        return map;
    }

    private void ensureProducts(ProductRepository products, Map<String, Category> categoryMap) {
        Map<String, Product> existingByName = new HashMap<>();
        for (Product existing : products.findAll()) {
            existingByName.put(existing.getName().trim().toLowerCase(Locale.ROOT), existing);
        }

        List<Product> toSave = new ArrayList<>();
        BigDecimal legacyUsdThreshold = new BigDecimal("250.00");

        for (SeedProduct item : seedCatalog()) {
            BigDecimal price = new BigDecimal(item.price());
            BigDecimal discount = item.discountPrice() == null ? null : new BigDecimal(item.discountPrice());
            Category category = categoryMap.get(item.category());
            String key = item.name().trim().toLowerCase(Locale.ROOT);
            Product existing = existingByName.get(key);

            if (existing == null) {
                toSave.add(new Product(item.name(), item.description(), price, discount, item.brand(), item.imageUrl(), item.stock(), category));
            } else if (existing.getPrice().compareTo(legacyUsdThreshold) < 0) {
                existing.update(item.name(), item.description(), price, discount, item.brand(), item.imageUrl(), existing.getStock(), category, existing.getStatus());
                toSave.add(existing);
            }
        }

        if (!toSave.isEmpty()) {
            products.saveAll(toSave);
        }
    }

    private static List<SeedProduct> seedCatalog() {
        return List.of(
                // Everyday (14)
                new SeedProduct("Everyday Canvas Tote", "A sturdy 16oz cotton canvas carryall with an inside zip pocket, curated by Tejas BV.", "1499.00", "1199.00", "Tejas BV", IMG_TOTE, 48, "Everyday"),
                new SeedProduct("Insulated Bottle", "A double-wall stainless steel bottle that keeps water cold for 24 hours.", "1299.00", null, "Common Goods", IMG_BOTTLE, 60, "Everyday"),
                new SeedProduct("Everyday Sneakers", "Lightweight low-top sneakers with a flexible natural rubber sole.", "4299.00", "3499.00", "Fieldwork", IMG_SHOE, 30, "Everyday"),
                new SeedProduct("Waxed Cotton Utility Pouch", "Water-resistant zip pouch sized for cables, keys, and daily pocket gear.", "899.00", "749.00", "Tejas BV", IMG_TOTE, 55, "Everyday"),
                new SeedProduct("Brass Key Ring", "Solid machined brass carabiner key ring that develops a natural patina.", "649.00", null, "Deccan Press", IMG_INTERIOR, 75, "Everyday"),
                new SeedProduct("Compact Monsoon Umbrella", "Wind-vented canopy with a matte beechwood handle and quick-dry sleeve.", "1399.00", null, "Fieldwork", IMG_INTERIOR, 42, "Everyday"),
                new SeedProduct("Full-Grain Card Sleeve", "Slim vegetable-tanned leather wallet holding up to six everyday cards.", "1599.00", "1299.00", "Tejas BV", IMG_TOTE, 36, "Everyday"),
                new SeedProduct("Foldable Market Net Bag", "Expandable organic cotton mesh tote that tucks into any coat pocket.", "499.00", null, "Common Goods", IMG_TOTE, 90, "Everyday"),
                new SeedProduct("Pocket Notebook Trio", "Set of three thread-stitched 90gsm dot-grid pocket notebooks.", "549.00", null, "Deccan Press", IMG_DESK, 84, "Everyday"),
                new SeedProduct("Steel Bento Lunch Box", "Leak-resistant 900ml food-grade stainless steel lunch carrier with divider.", "1699.00", "1399.00", "Common Goods", IMG_BOTTLE, 34, "Everyday"),
                new SeedProduct("Combed Cotton Crew Socks", "Three-pack breathable everyday socks with reinforced heel and toe.", "799.00", null, "Studio Loom", IMG_SHOE, 65, "Everyday"),
                new SeedProduct("Bamboo Travel Cutlery Roll", "Reusable fork, spoon, knife, and straw wrapped in washed linen.", "699.00", null, "Veda Craft", IMG_INTERIOR, 52, "Everyday"),
                new SeedProduct("Washed Twill Everyday Cap", "Unstructured six-panel cotton twill cap with brass strap adjuster.", "999.00", "849.00", "Tejas BV", IMG_SHOE, 40, "Everyday"),
                new SeedProduct("Canvas Weekender Duffel", "Carry-on sized heavyweight duffel with leather grab handles and shoulder strap.", "4899.00", null, "Fieldwork", IMG_TOTE, 22, "Everyday"),

                // Home (14)
                new SeedProduct("Soft Knit Throw", "A textured handloomed throw for the sofa, reading chair, or slow mornings.", "2999.00", null, "Hearth", IMG_HOME, 24, "Home"),
                new SeedProduct("Ceramic Desk Lamp", "A warm, adjustable lamp with a matte stoneware base curated by Tejas BV.", "3899.00", null, "Tejas BV", IMG_LAMP, 16, "Home"),
                new SeedProduct("Belgian Linen Cushion Cover", "Pre-washed breathable linen cushion cover with concealed brass zip.", "1399.00", "1099.00", "Studio Loom", IMG_HOME, 38, "Home"),
                new SeedProduct("Wheel-Thrown Stoneware Vase", "Minimalist speckled ceramic vase crafted for dried botanicals or fresh stems.", "1899.00", null, "Hearth", IMG_INTERIOR, 28, "Home"),
                new SeedProduct("Pure Beeswax Pillar Candles", "Pair of unscented, slow-burning natural beeswax candles.", "949.00", null, "Veda Craft", IMG_LIVING, 46, "Home"),
                new SeedProduct("Braided Jute Area Rug", "Hand-braided natural jute rug (4x6 ft) that anchors living spaces.", "5499.00", "4699.00", "Kora Living", IMG_HOME, 14, "Home"),
                new SeedProduct("Solid Oak Serving Tray", "Satin-oiled wooden tray with chamfered edges for tea or bedside display.", "2199.00", null, "Hearth", IMG_LIVING, 25, "Home"),
                new SeedProduct("Fluted Glass Carafe Set", "Bedside borosilicate carafe with matching tumbler lid.", "1199.00", null, "Common Goods", IMG_BOTTLE, 40, "Home"),
                new SeedProduct("Waffle Cotton Bath Towel Set", "Two absorbent long-staple cotton bath sheets in warm oatmeal.", "2499.00", "1999.00", "Studio Loom", IMG_HOME, 32, "Home"),
                new SeedProduct("Cast Brass Incense Holder", "Heavy minimalist incense tray catching ash cleanly.", "799.00", null, "Tejas BV", IMG_INTERIOR, 50, "Home"),
                new SeedProduct("Matte Terracotta Planter", "Breathable clay pot with matching drainage saucer for indoor plants.", "1099.00", null, "Veda Craft", IMG_LIVING, 35, "Home"),
                new SeedProduct("Merino Wool Felt Coasters", "Set of four thick heat-resistant coasters for dining and desk.", "599.00", null, "Kora Living", IMG_DESK, 68, "Home"),
                new SeedProduct("Vetiver Amber Reed Diffuser", "Earthy Indian vetiver and cedarwood diffuser with rattan reeds.", "1499.00", "1249.00", "Veda Craft", IMG_INTERIOR, 30, "Home"),
                new SeedProduct("Handloom Cotton Bedspread", "Lightweight reversible king bedspread woven by artisan clusters.", "3999.00", null, "Tejas BV", IMG_HOME, 19, "Home"),

                // Technology (14)
                new SeedProduct("Studio Headphones", "Comfortable over-ear wireless headphones with balanced acoustic tuning.", "6499.00", "5499.00", "North Audio", IMG_TECH, 18, "Technology"),
                new SeedProduct("Tactile Mechanical Keyboard", "Compact 75% hot-swappable wireless keyboard with PBT keycaps.", "7499.00", "6499.00", "North Audio", IMG_DESK, 20, "Technology"),
                new SeedProduct("Braided USB-C 100W Cable", "2-meter woven nylon fast-charging and data cable with aluminum tips.", "799.00", null, "Tejas BV", IMG_LAPTOP, 85, "Technology"),
                new SeedProduct("Anodized Laptop Stand", "Precision-milled aluminum riser for better posture and airflow.", "2299.00", null, "North Audio", IMG_LAPTOP, 33, "Technology"),
                new SeedProduct("Linen Wireless Charging Pad", "15W Qi fast charger wrapped in woven fabric with non-slip cork base.", "1799.00", "1499.00", "Tejas BV", IMG_DESK, 44, "Technology"),
                new SeedProduct("Portable Acoustic Speaker", "Compact anodized speaker with 14-hour battery life and rich midrange.", "4999.00", null, "North Audio", IMG_TECH, 24, "Technology"),
                new SeedProduct("E-Ink Minimal Desk Clock", "Glare-free paper-like display showing time, temperature, and timer.", "2799.00", null, "Common Goods", IMG_DESK, 27, "Technology"),
                new SeedProduct("Vegan Leather Desk Pad", "Extended 80x40cm smooth writing and mouse surface.", "1399.00", "1149.00", "Tejas BV", IMG_DESK, 48, "Technology"),
                new SeedProduct("Slim 10000mAh Power Bank", "Pocket-friendly USB-C PD battery pack for phones and tablets.", "2499.00", null, "North Audio", IMG_TECH, 39, "Technology"),
                new SeedProduct("Acoustic In-Ear Monitors", "Balanced-driver wired earphones with braided detachable cable.", "2999.00", null, "North Audio", IMG_TECH, 31, "Technology"),
                new SeedProduct("Asymmetric Monitor Light Bar", "Warm-to-cool dimmable desk light that eliminates screen glare.", "3299.00", "2799.00", "Tejas BV", IMG_LAMP, 22, "Technology"),
                new SeedProduct("Machined USB-C 7-in-1 Hub", "Compact aluminum adapter with HDMI 4K, SD reader, and 100W passthrough.", "2699.00", null, "North Audio", IMG_LAPTOP, 35, "Technology"),
                new SeedProduct("Wool Felt 14-inch Laptop Sleeve", "Cushioned merino felt sleeve with magnetic closure and pen loop.", "1899.00", null, "Kora Living", IMG_LAPTOP, 41, "Technology"),
                new SeedProduct("Precision Aluminum Stylus", "Tilt-sensitive rechargeable stylus with magnetic attachment.", "2199.00", null, "North Audio", IMG_DESK, 29, "Technology"),

                // Kitchen (14)
                new SeedProduct("Ceramic Pour-Over Dripper", "Ribbed stoneware coffee dripper brewed for clean, sweet filter cups.", "1299.00", null, "Hearth", IMG_DESK, 44, "Kitchen"),
                new SeedProduct("Seasoned Cast Iron Skillet", "Heavy-gauge 10-inch skillet built to sear, bake, and last generations.", "2699.00", "2299.00", "Tejas BV", IMG_INTERIOR, 26, "Kitchen"),
                new SeedProduct("Bamboo Matcha Whisk Set", "Hand-carved 100-prong chasen whisk, scoop, and ceramic stand.", "1499.00", null, "Veda Craft", IMG_INTERIOR, 35, "Kitchen"),
                new SeedProduct("End-Grain Walnut Chopping Board", "Thick knife-friendly hardwood prep board with recessed juice groove.", "2499.00", null, "Hearth", IMG_LIVING, 23, "Kitchen"),
                new SeedProduct("Speckled Stoneware Mug Pair", "Two 300ml hand-glazed mugs with comfortable thumb-rest handles.", "1199.00", "999.00", "Tejas BV", IMG_DESK, 54, "Kitchen"),
                new SeedProduct("Double-Wall French Press", "Borosilicate glass coffee press with fine stainless mesh plunger.", "2199.00", null, "Common Goods", IMG_BOTTLE, 31, "Kitchen"),
                new SeedProduct("Forged Carbon Santoku Knife", "Balanced 7-inch all-purpose chef knife with pakkawood grip.", "3499.00", null, "Fieldwork", IMG_INTERIOR, 18, "Kitchen"),
                new SeedProduct("Gooseneck Pouring Kettle", "Matte black stovetop kettle with precision spout for pour-over coffee.", "2899.00", "2499.00", "Tejas BV", IMG_BOTTLE, 27, "Kitchen"),
                new SeedProduct("Amber Glass Spice Jar Trio", "Three airtight UV-protective spice jars with bamboo spoons.", "899.00", null, "Common Goods", IMG_INTERIOR, 58, "Kitchen"),
                new SeedProduct("Heavy Linen Kitchen Apron", "Cross-back washed linen apron with deep utility pockets.", "1599.00", null, "Studio Loom", IMG_HOME, 36, "Kitchen"),
                new SeedProduct("Stackable Pantry Glass Jars", "Set of four wide-mouth borosilicate canisters with silicone seals.", "1999.00", null, "Common Goods", IMG_BOTTLE, 34, "Kitchen"),
                new SeedProduct("Hand-Carved Granite Mortar", "Solid stone mortar and pestle for fresh spice pastes and chutneys.", "1799.00", "1499.00", "Veda Craft", IMG_LIVING, 29, "Kitchen"),
                new SeedProduct("Brushed Steel Measuring Spoons", "Nesting set of six heavy-gauge metric and tablespoon measures.", "749.00", null, "Common Goods", IMG_INTERIOR, 64, "Kitchen"),
                new SeedProduct("Handmade Espresso Cup Duo", "Two 90ml thick-walled ceramic cups for cortados and espresso.", "849.00", null, "Hearth", IMG_DESK, 47, "Kitchen"),

                // Workspace (14)
                new SeedProduct("Machined Brass Fountain Pen", "Weighted pocket-friendly fountain pen with smooth German nib.", "2299.00", "1899.00", "Tejas BV", IMG_DESK, 38, "Workspace"),
                new SeedProduct("Solid Teak Monitor Riser", "Hand-finished wooden desk shelf creating hidden storage underneath.", "3699.00", null, "Kora Living", IMG_LAPTOP, 21, "Workspace"),
                new SeedProduct("Lay-Flat Hardcover Journal", "192-page fountain-pen-friendly 120gsm linen-bound notebook.", "899.00", null, "Deccan Press", IMG_DESK, 72, "Workspace"),
                new SeedProduct("Modular Beechwood Desk Tray", "Three-piece wooden organizer for pens, clips, and daily notes.", "1499.00", null, "Hearth", IMG_DESK, 40, "Workspace"),
                new SeedProduct("Brushed Steel Paperweight", "Minimal geometric desk weight milled from solid stainless steel.", "999.00", null, "Deccan Press", IMG_INTERIOR, 45, "Workspace"),
                new SeedProduct("Archival Kraft Folder Set", "Pack of ten heavy 350gsm A4 project folders with cotton tie.", "649.00", null, "Deccan Press", IMG_DESK, 66, "Workspace"),
                new SeedProduct("Matte Ceramic Pen Tumbler", "Heavy weighted stoneware holder for pens, brushes, and scissors.", "799.00", "649.00", "Tejas BV", IMG_LAMP, 52, "Workspace"),
                new SeedProduct("Powder-Coated Task Board", "Magnetic desktop steel easel with oak base for focus cards.", "1699.00", null, "Tejas BV", IMG_LAPTOP, 29, "Workspace"),
                new SeedProduct("Walnut Keyboard Wrist Rest", "Ergonomic angled wooden palm support for 75% mechanical keyboards.", "1199.00", null, "Kora Living", IMG_DESK, 37, "Workspace"),
                new SeedProduct("Refillable Brass Rollerball", "Balanced metal barrel accepting standard ceramic roller refills.", "1599.00", null, "Deccan Press", IMG_DESK, 43, "Workspace"),
                new SeedProduct("Architectural Bookends Pair", "Folded matte steel bookends with cork undersides.", "1399.00", null, "Hearth", IMG_LIVING, 32, "Workspace"),
                new SeedProduct("Anodized Drafting Scale Ruler", "Laser-etched triangular architectural scale in matte charcoal.", "699.00", null, "Deccan Press", IMG_DESK, 59, "Workspace"),
                new SeedProduct("Brass Sticky Note Dispenser", "Weighted desktop tray holding 3x3-inch memo pads neatly.", "849.00", null, "Tejas BV", IMG_DESK, 48, "Workspace"),
                new SeedProduct("Task Lamp with Brass Arm", "Articulated reading light with warm 2700K LED bulb included.", "4299.00", "3699.00", "Tejas BV", IMG_LAMP, 17, "Workspace"),

                // Apparel (14)
                new SeedProduct("Heavyweight Combed Cotton Tee", "Boxy 260gsm organic cotton t-shirt with structured rib collar.", "1199.00", "999.00", "Tejas BV", IMG_SHOE, 62, "Apparel"),
                new SeedProduct("Relaxed Linen Overshirt", "Breathable slub linen layer designed for warm days and cool evenings.", "2899.00", null, "Studio Loom", IMG_HOME, 28, "Apparel"),
                new SeedProduct("Selvedge Denim Chore Jacket", "12oz unwashed indigo work jacket with four deep utility pockets.", "4999.00", "4299.00", "Fieldwork", IMG_SHOE, 20, "Apparel"),
                new SeedProduct("Pleated Cotton Chino Trousers", "Tapered organic twill trousers with corozo nut buttons.", "3199.00", null, "Studio Loom", IMG_SHOE, 34, "Apparel"),
                new SeedProduct("Waffle Knit Cotton Cardigan", "Midweight textured cardigan ideal for studio air-conditioning.", "3499.00", null, "Tejas BV", IMG_HOME, 24, "Apparel"),
                new SeedProduct("Crisp Poplin Everyday Shirt", "Single-needle tailored cotton poplin shirt in soft chalk white.", "2499.00", null, "Studio Loom", IMG_LIVING, 39, "Apparel"),
                new SeedProduct("French Terry Crewneck", "Loopback 380gsm cotton sweatshirt garment-dyed for softness.", "2699.00", "2199.00", "Fieldwork", IMG_SHOE, 31, "Apparel"),
                new SeedProduct("Canvas Workwear Overshirt", "Garment-washed duck canvas jacket built for daily wear.", "3899.00", null, "Fieldwork", IMG_TOTE, 23, "Apparel"),
                new SeedProduct("Tailored Drawstring Linen Shorts", "Airy 7-inch inseam linen shorts with internal cotton drawcord.", "1899.00", null, "Studio Loom", IMG_HOME, 41, "Apparel"),
                new SeedProduct("Slub Cotton Henley Tee", "Long-sleeve three-button henley in breathable textured jersey.", "1499.00", null, "Tejas BV", IMG_SHOE, 46, "Apparel"),
                new SeedProduct("Fine Merino Crew Sweater", "Temperature-regulating extra-fine wool knit for layering.", "4499.00", "3899.00", "Studio Loom", IMG_HOME, 19, "Apparel"),
                new SeedProduct("Handloom Madras Check Shirt", "Heritage yarn-dyed cotton check woven in southern India.", "2299.00", null, "Tejas BV", IMG_LIVING, 33, "Apparel"),
                new SeedProduct("Organic Cotton Lounge Pants", "Relaxed elastic-waist everyday pants in soft brushed twill.", "1999.00", null, "Kora Living", IMG_HOME, 44, "Apparel"),
                new SeedProduct("Seam-Sealed Monsoon Parka", "Packable waterproof shell jacket with storm flap and hood.", "5499.00", null, "Fieldwork", IMG_SHOE, 18, "Apparel"),

                // Wellness (14)
                new SeedProduct("Natural Cork Yoga Mat", "High-grip antimicrobial Portuguese cork and natural rubber mat.", "3299.00", "2799.00", "Veda Craft", IMG_LIVING, 26, "Wellness"),
                new SeedProduct("Cedar & Bergamot Body Wash", "Plant-derived gentle cleanser in a refillable amber glass pump.", "799.00", null, "Veda Craft", IMG_BOTTLE, 54, "Wellness"),
                new SeedProduct("Pure Copper Tongue Cleaner", "Traditional Ayurvedic antimicrobial morning care tool in pouch.", "399.00", null, "Veda Craft", IMG_INTERIOR, 95, "Wellness"),
                new SeedProduct("Flaxseed Linen Eye Pillow", "Cooling lavender and flaxseed eye mask with washable linen cover.", "699.00", null, "Tejas BV", IMG_HOME, 58, "Wellness"),
                new SeedProduct("Beechwood Dry Body Brush", "Natural tampico bristle brush for gentle daily exfoliation.", "849.00", null, "Veda Craft", IMG_LIVING, 42, "Wellness"),
                new SeedProduct("Botanical Essential Oil Trio", "Pure eucalyptus, sweet orange, and cedarwood 15ml dropper set.", "1399.00", "1149.00", "Veda Craft", IMG_INTERIOR, 49, "Wellness"),
                new SeedProduct("Double-Wall Herbal Tea Tumbler", "420ml glass infuser flask with stainless steel tea basket.", "1499.00", null, "Common Goods", IMG_BOTTLE, 38, "Wellness"),
                new SeedProduct("Weighted Mulberry Sleep Mask", "Wraparound light-blocking mask for uninterrupted rest.", "1299.00", null, "Tejas BV", IMG_HOME, 41, "Wellness"),
                new SeedProduct("Kaolin & Turmeric Clay Mask", "Gentle mineral clay treatment for calm, balanced skin.", "949.00", null, "Veda Craft", IMG_INTERIOR, 46, "Wellness"),
                new SeedProduct("Extendable Bamboo Bath Caddy", "Slatted bathtub bridge with book stand and mug recess.", "1999.00", null, "Kora Living", IMG_LIVING, 22, "Wellness"),
                new SeedProduct("Raw Shea & Vetiver Hand Balm", "Fast-absorbing rich moisturizer in a recyclable aluminum tube.", "599.00", null, "Veda Craft", IMG_INTERIOR, 63, "Wellness"),
                new SeedProduct("Himalayan Epsom Bath Soak", "Mineral-rich bath salts infused with crushed rosemary and mint.", "749.00", "599.00", "Veda Craft", IMG_LIVING, 51, "Wellness"),
                new SeedProduct("High-Density Mobility Roller", "Textured recovery roller for post-workday shoulder and back relief.", "1699.00", null, "Fieldwork", IMG_INTERIOR, 30, "Wellness"),
                new SeedProduct("Sandalwood Room & Linen Mist", "Subtle botanical spray for pillows, curtains, and calm rooms.", "899.00", null, "Tejas BV", IMG_BOTTLE, 47, "Wellness"),

                // Travel (14)
                new SeedProduct("Leather Passport & Ticket Folio", "Structured travel wallet holding passport, boarding pass, and pen.", "2199.00", "1799.00", "Tejas BV", IMG_TOTE, 33, "Travel"),
                new SeedProduct("Compression Packing Cube Set", "Four lightweight ripstop nylon organizers for neat suitcases.", "1599.00", null, "Fieldwork", IMG_TOTE, 45, "Travel"),
                new SeedProduct("Lightweight Merino Travel Scarf", "Generous breathable wrap that doubles as a flight blanket.", "2499.00", null, "Studio Loom", IMG_HOME, 27, "Travel"),
                new SeedProduct("Silicone Carry-On Bottle Kit", "Four TSA-ready leakproof travel bottles in a clear zip pouch.", "699.00", null, "Common Goods", IMG_BOTTLE, 68, "Travel"),
                new SeedProduct("Foldable Suede Travel Slippers", "Soft packable indoor slippers with leather pouch for flights.", "1399.00", null, "Kora Living", IMG_SHOE, 31, "Travel"),
                new SeedProduct("Engraved Brass Luggage Tag", "Covered privacy leather strap with solid brass buckle.", "799.00", null, "Tejas BV", IMG_TOTE, 57, "Travel"),
                new SeedProduct("Waxed Canvas Dopp Kit", "Wide-opening wash bag with waterproof wipe-clean lining.", "1699.00", "1399.00", "Fieldwork", IMG_TOTE, 39, "Travel"),
                new SeedProduct("Quick-Dry Turkish Travel Towel", "Compact sand-resistant loomed cotton towel for trips and gym.", "1199.00", null, "Studio Loom", IMG_HOME, 44, "Travel"),
                new SeedProduct("Compact 8x25 Field Binoculars", "Pocket-sized coated optics with canvas neck strap and case.", "4499.00", null, "North Audio", IMG_TECH, 16, "Travel"),
                new SeedProduct("Memory Foam Travel Neck Pillow", "Ergonomic snap-closure neck support with removable bamboo cover.", "1499.00", null, "Kora Living", IMG_HOME, 36, "Travel"),
                new SeedProduct("Weatherproof Crossbody Sling", "4-liter recycled ripstop sling with quick-release magnetic buckle.", "2299.00", "1899.00", "Tejas BV", IMG_TOTE, 42, "Travel"),
                new SeedProduct("Tech & Cable Travel Organizer", "Padded accordion pouch keeping chargers, adapters, and SD cards tidy.", "1299.00", null, "North Audio", IMG_LAPTOP, 53, "Travel"),
                new SeedProduct("Wide-Mouth 750ml Trail Flask", "Powder-coated insulated steel flask built for road trips and hikes.", "1599.00", null, "Common Goods", IMG_BOTTLE, 49, "Travel"),
                new SeedProduct("Polycarbonate Cabin Suitcase", "40L matte carry-on spinner with silent Hinomoto-style wheels.", "8999.00", "7699.00", "Tejas BV", IMG_INTERIOR, 15, "Travel")
        );
    }
}
