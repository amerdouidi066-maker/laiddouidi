package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackedAccountEntity::class,
        QuestBoxEntity::class,
        QuestTaskEntity::class,
        PromoCodeEntity::class,
        WeeklyLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questDao(): QuestDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "quest_helper_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object SeedData {
    val starterBoxes: List<QuestBoxEntity> = listOf(
        QuestBoxEntity(
            boxId = "gossip_harbor",
            name = "Gossip Harbor",
            nameAr = "Gossip Harbor",
            packageName = "com.mergegames.gossipharbor",
            category = "Merge & Story",
            originalCost = 4,
            discountedCost = 2,
            isPopular = true,
            isHot = true,
            colorStartHex = 0xFF10B981,
            colorEndHex = 0xFF047857,
            monogram = "GH",
            rewardPointsHint = 25
        ),
        QuestBoxEntity(
            boxId = "pokemon_tcgp",
            name = "Pokémon TCGP",
            nameAr = "Pokémon TCGP",
            packageName = "jp.pokemon.pokemontcgp",
            category = "Card Game",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = true,
            colorStartHex = 0xFF0EA5E9,
            colorEndHex = 0xFF2563EB,
            monogram = "PT",
            rewardPointsHint = 20
        ),
        QuestBoxEntity(
            boxId = "yalla_ludo",
            name = "Yalla Ludo",
            nameAr = "يلا لودو",
            packageName = "com.yalla.yallagames",
            category = "Board & Social",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = false,
            colorStartHex = 0xFF06B6D4,
            colorEndHex = 0xFF0284C7,
            monogram = "YL",
            rewardPointsHint = 15
        ),
        QuestBoxEntity(
            boxId = "arknights_endfield",
            name = "Arknights: Endfield",
            nameAr = "Arknights: Endfield",
            packageName = "com.gryphline.endfield.gp",
            category = "Action RPG",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = false,
            colorStartHex = 0xFFF59E0B,
            colorEndHex = 0xFFB45309,
            monogram = "AE",
            rewardPointsHint = 30
        ),
        QuestBoxEntity(
            boxId = "ea_sports_fc",
            name = "EA SPORTS FC",
            nameAr = "EA SPORTS FC",
            packageName = "com.ea.gp.fifamobile",
            category = "Sports",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = false,
            colorStartHex = 0xFF1E293B,
            colorEndHex = 0xFF475569,
            monogram = "FC",
            rewardPointsHint = 20
        ),
        QuestBoxEntity(
            boxId = "farm_heroes",
            name = "Farm Heroes Saga",
            nameAr = "Farm Heroes Saga",
            packageName = "com.king.farmheroessaga",
            category = "Match 3",
            originalCost = 3,
            discountedCost = 2,
            isPopular = false,
            isHot = false,
            colorStartHex = 0xFF84CC16,
            colorEndHex = 0xFF16A34A,
            monogram = "FH",
            rewardPointsHint = 15
        ),
        QuestBoxEntity(
            boxId = "rise_of_castles",
            name = "Rise of Castles",
            nameAr = "Rise of Castles",
            packageName = "com.im30.ROE.gp",
            category = "Strategy",
            originalCost = 3,
            discountedCost = 2,
            isPopular = false,
            isHot = false,
            colorStartHex = 0xFF9A3412,
            colorEndHex = 0xFF431407,
            monogram = "RC",
            rewardPointsHint = 25
        ),
        QuestBoxEntity(
            boxId = "pokemon_masters",
            name = "Pokémon Masters EX",
            nameAr = "Pokémon Masters EX",
            packageName = "com.dena.a12026418",
            category = "RPG",
            originalCost = 3,
            discountedCost = 2,
            isPopular = false,
            isHot = false,
            colorStartHex = 0xFFFB923C,
            colorEndHex = 0xFFEA580C,
            monogram = "PM",
            rewardPointsHint = 20
        ),
        QuestBoxEntity(
            boxId = "whiteout_survival",
            name = "Whiteout Survival",
            nameAr = "Whiteout Survival",
            packageName = "com.gof.global",
            category = "Survival Strategy",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = true,
            colorStartHex = 0xFF38BDF8,
            colorEndHex = 0xFF0369A1,
            monogram = "WS",
            rewardPointsHint = 25
        ),
        QuestBoxEntity(
            boxId = "fruit_ninja",
            name = "Fruit Ninja",
            nameAr = "Fruit Ninja",
            packageName = "com.halfbrick.fruitninjafree",
            category = "Arcade",
            originalCost = 3,
            discountedCost = 2,
            isPopular = false,
            isHot = false,
            colorStartHex = 0xFFEF4444,
            colorEndHex = 0xFF991B1B,
            monogram = "FN",
            rewardPointsHint = 10
        ),
        QuestBoxEntity(
            boxId = "clash_royale",
            name = "Clash Royale",
            nameAr = "كلاش رويال",
            packageName = "com.supercell.clashroyale",
            category = "Strategy",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = false,
            colorStartHex = 0xFF3B82F6,
            colorEndHex = 0xFF1D4ED8,
            monogram = "CR",
            rewardPointsHint = 20
        ),
        QuestBoxEntity(
            boxId = "brawl_stars",
            name = "Brawl Stars",
            nameAr = "برول ستارز",
            packageName = "com.supercell.brawlstars",
            category = "Action",
            originalCost = 3,
            discountedCost = 2,
            isPopular = true,
            isHot = false,
            colorStartHex = 0xFFFACC15,
            colorEndHex = 0xFFCA8A04,
            monogram = "BS",
            rewardPointsHint = 20
        ),
        QuestBoxEntity(
            boxId = "candy_crush",
            name = "Candy Crush Saga",
            nameAr = "كاندي كراش",
            packageName = "com.king.candycrushsaga",
            category = "Match 3",
            originalCost = 3,
            discountedCost = 2,
            isPopular = false,
            isHot = false,
            colorStartHex = 0xFFEC4899,
            colorEndHex = 0xFFBE185D,
            monogram = "CC",
            rewardPointsHint = 15
        ),
        QuestBoxEntity(
            boxId = "genshin_impact",
            name = "Genshin Impact",
            nameAr = "غينشين إمباكت",
            packageName = "com.miHoYo.GenshinImpact",
            category = "Open World RPG",
            originalCost = 4,
            discountedCost = 2,
            isPopular = true,
            isHot = false,
            colorStartHex = 0xFF6366F1,
            colorEndHex = 0xFF4338CA,
            monogram = "GI",
            rewardPointsHint = 30
        )
    )

    val starterTasks: List<QuestTaskEntity> = listOf(
        // Gossip Harbor (matches bot script tasks)
        QuestTaskEntity("gh_1", "gossip_harbor", "Starter Snack Bar", "فتح مطعم الوجبات الخفيفة الأول", 8),
        QuestTaskEntity("gh_2", "gossip_harbor", "Welcome to Brimwave", "الوصول إلى بريم ويف وإكمال المقدمة", 7),
        QuestTaskEntity("gh_3", "gossip_harbor", "Leveled Up", "رفع مستوى الحساب وإكمال دمج العناصر", 10),
        // Pokémon TCGP (matches bot script tasks)
        QuestTaskEntity("pt_1", "pokemon_tcgp", "Use pack stamina to open booster packs", "استخدام الطاقة لفتح حزم البطاقات", 8),
        QuestTaskEntity("pt_2", "pokemon_tcgp", "Complete a Wonder Pick", "تجربة السحب العشوائي Wonder Pick", 6),
        QuestTaskEntity("pt_3", "pokemon_tcgp", "Win solo battles", "الفوز في المعارك الفردية Solo Battle", 6),
        // Yalla Ludo
        QuestTaskEntity("yl_1", "yalla_ludo", "Play 1 classic Ludo match", "لعب مباراة لودو كلاسيكية واحدة", 5),
        QuestTaskEntity("yl_2", "yalla_ludo", "Send a greeting in match", "إرسال تحية داخل الغرفة", 5),
        QuestTaskEntity("yl_3", "yalla_ludo", "Claim daily dice chest", "استلام صندوق النرد اليومي", 5),
        // Arknights: Endfield
        QuestTaskEntity("ae_1", "arknights_endfield", "Complete tutorial sortie", "إكمال المهمة التدريبية الأولى", 10),
        QuestTaskEntity("ae_2", "arknights_endfield", "Upgrade 1 operator", "تطوير عميل واحد في الفريق", 10),
        QuestTaskEntity("ae_3", "arknights_endfield", "Explore sector beacon", "تفعيل منارة الاستكشاف", 10),
        // EA SPORTS FC
        QuestTaskEntity("fc_1", "ea_sports_fc", "Finish skill training drill", "إنهاء تدريب المهارات الأساسي", 7),
        QuestTaskEntity("fc_2", "ea_sports_fc", "Win 1 attack match", "الفوز بمباراة هجومية واحدة", 8),
        QuestTaskEntity("fc_3", "ea_sports_fc", "Open daily reward pack", "فتح حزمة المكافأة اليومية", 5),
        // Farm Heroes Saga
        QuestTaskEntity("fh_1", "farm_heroes", "Clear 3 farm levels", "اجتياز 3 مراحل في المزرعة", 5),
        QuestTaskEntity("fh_2", "farm_heroes", "Collect 50 cropsies", "جمع 50 محصولاً", 5),
        QuestTaskEntity("fh_3", "farm_heroes", "Trigger hero mode once", "تفعيل وضع البطل مرة واحدة", 5),
        // Rise of Castles
        QuestTaskEntity("rc_1", "rise_of_castles", "Upgrade castle to level 3", "ترقية القلعة للمستوى 3", 10),
        QuestTaskEntity("rc_2", "rise_of_castles", "Train 50 footmen", "تدريب 50 جندياً", 8),
        QuestTaskEntity("rc_3", "rise_of_castles", "Claim alliance gift", "استلام هدية التحالف", 7),
        // Pokémon Masters EX
        QuestTaskEntity("pm_1", "pokemon_masters", "Clear chapter 1 story", "إنهاء الفصل الأول من القصة", 7),
        QuestTaskEntity("pm_2", "pokemon_masters", "Level up sync pair", "رفع مستوى ثنائي المزامنة", 7),
        QuestTaskEntity("pm_3", "pokemon_masters", "Claim daily voucher", "استلام القسيمة اليومية", 6),
        // Whiteout Survival
        QuestTaskEntity("ws_1", "whiteout_survival", "Upgrade furnace level", "ترقية الفرن الرئيسي", 10),
        QuestTaskEntity("ws_2", "whiteout_survival", "Complete 1 exploration stage", "إنهاء مرحلة استكشاف", 8),
        QuestTaskEntity("ws_3", "whiteout_survival", "Gather resources on world map", "جمع الموارد من الخريطة", 7),
        // Fruit Ninja
        QuestTaskEntity("fn_1", "fruit_ninja", "Slice 100 fruits in Classic", "تقطيع 100 فاكهة في الوضع الكلاسيكي", 4),
        QuestTaskEntity("fn_2", "fruit_ninja", "Score a 3-fruit combo", "تحقيق كومبو ثلاثي", 3),
        QuestTaskEntity("fn_3", "fruit_ninja", "Complete a Zen round", "إتمام جولة في وضع Zen", 3),
        // Clash Royale
        QuestTaskEntity("cr_1", "clash_royale", "Win 1 arena battle", "الفوز بمعركة واحدة في الساحة", 8),
        QuestTaskEntity("cr_2", "clash_royale", "Upgrade a card", "ترقية بطاقة واحدة", 6),
        QuestTaskEntity("cr_3", "clash_royale", "Open daily crown chest", "فتح صندوق التيجان اليومي", 6),
        // Brawl Stars
        QuestTaskEntity("bs_1", "brawl_stars", "Play 2 showdown matches", "لعب مباراتين في Showdown", 7),
        QuestTaskEntity("bs_2", "brawl_stars", "Complete a daily quest", "إكمال مهمة يومية", 7),
        QuestTaskEntity("bs_3", "brawl_stars", "Collect mastery tokens", "جمع نقاط الإتقان", 6),
        // Candy Crush Saga
        QuestTaskEntity("cc_1", "candy_crush", "Pass 3 candy levels", "اجتياز 3 مستويات", 5),
        QuestTaskEntity("cc_2", "candy_crush", "Create a striped candy", "صنع حلوى مخططة", 5),
        QuestTaskEntity("cc_3", "candy_crush", "Spin daily booster wheel", "تدوير عجلة الحظ اليومية", 5),
        // Genshin Impact
        QuestTaskEntity("gi_1", "genshin_impact", "Complete daily commissions", "إنجاز المهام اليومية", 10),
        QuestTaskEntity("gi_2", "genshin_impact", "Use original resin", "استخدام الريزن في الدنجن", 10),
        QuestTaskEntity("gi_3", "genshin_impact", "Claim Adventurers Guild bonus", "استلام مكافأة نقابة المغامرين", 10)
    )

    val starterPromoCodes: List<PromoCodeEntity> = listOf(
        PromoCodeEntity("WELCOME5", 5),
        PromoCodeEntity("QUEST10", 10),
        PromoCodeEntity("BONUS3", 3)
    )
}
