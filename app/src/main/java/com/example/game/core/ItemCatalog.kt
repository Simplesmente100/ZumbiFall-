package com.example.game.core

object ItemCatalog {
    val items: Map<String, ItemDef> = listOf(
        ItemDef("wood", "Madeira", ItemCategory.MATERIAL, 0.8f, description = "Troncos e tábuas para fogueiras, abrigos e muros."),
        ItemDef("stone", "Pedra", ItemCategory.MATERIAL, 1.2f, description = "Rocha bruta usada em fogueiras e ferramentas."),
        ItemDef("scrap", "Sucata Metálica", ItemCategory.MATERIAL, 1.0f, description = "Restos industriais essenciais para crafting e veículos."),
        ItemDef("fuel", "Combustível", ItemCategory.FUEL, 1.5f, rarity = ItemRarity.UNCOMMON, description = "Gasolina para geradores e veículos."),
        ItemDef("radio_chip", "Componente Eletrônico", ItemCategory.TECH, 0.4f, rarity = ItemRarity.UNCOMMON, description = "Circuitos recuperados para energia solar, baterias e rádio."),
        ItemDef("blueprint", "Projeto Tecnológico", ItemCategory.TECH, 0.1f, rarity = ItemRarity.RARE, description = "Esquema técnico encontrado em bases militares e Colossos."),
        ItemDef("repair_kit", "Kit de Reparo", ItemCategory.TOOL, 1.1f, rarity = ItemRarity.UNCOMMON, description = "Restaura integridade de veículos e equipamentos."),
        ItemDef("berries", "Frutas Silvestres", ItemCategory.FOOD, 0.2f, hungerRestore = 16f, thirstRestore = 8f, description = "Colhidas na floresta. Alimento leve e rápido."),
        ItemDef("canned_food", "Comida Enlatada", ItemCategory.FOOD, 0.6f, rarity = ItemRarity.UNCOMMON, hungerRestore = 38f, healthRestore = 5f, description = "Conserva pré-Colapso de alto valor nutricional."),
        ItemDef("raw_meat", "Carne Crua", ItemCategory.FOOD, 0.45f, hungerRestore = 18f, description = "Carne de caça. Asse na fogueira para evitar intoxicação."),
        ItemDef("cooked_meat", "Carne Assada", ItemCategory.FOOD, 0.4f, rarity = ItemRarity.UNCOMMON, hungerRestore = 46f, healthRestore = 12f, description = "Refeição nutritiva preparada na fogueira."),
        ItemDef("raw_fish", "Peixe Cru", ItemCategory.FOOD, 0.4f, hungerRestore = 14f, thirstRestore = 4f, description = "Pescado no lago. Cozinhe antes de comer para evitar intoxicação."),
        ItemDef("cooked_fish", "Peixe Assado", ItemCategory.FOOD, 0.35f, rarity = ItemRarity.UNCOMMON, hungerRestore = 38f, thirstRestore = 6f, healthRestore = 10f, description = "Fonte leve de proteína e hidratação segura."),
        ItemDef("egg", "Ovo Fresco", ItemCategory.FOOD, 0.15f, hungerRestore = 12f, description = "Produzido continuamente pelo Galinheiro. Cozinhe para maior efeito."),
        ItemDef("boiled_egg", "Ovo Cozido", ItemCategory.FOOD, 0.15f, rarity = ItemRarity.COMMON, hungerRestore = 24f, healthRestore = 6f, description = "Lanche prático e seguro de energia."),
        ItemDef("dirty_water", "Água Contaminada", ItemCategory.WATER, 0.5f, thirstRestore = 24f, radiationReduce = -8f, description = "Sacia a sede, mas aumenta radiação e risco de intoxicação."),
        ItemDef("clean_water", "Água Purificada", ItemCategory.WATER, 0.5f, rarity = ItemRarity.UNCOMMON, thirstRestore = 44f, radiationReduce = 4f, description = "Água segura após filtragem ou fervura."),
        ItemDef("herb", "Erva Medicinal", ItemCategory.MEDICAL, 0.15f, healthRestore = 10f, curesPoison = true, description = "Planta resistente usada em bandagens e tônicos."),
        ItemDef("bandage", "Bandagem", ItemCategory.MEDICAL, 0.2f, healthRestore = 28f, curesBleed = true, description = "Estanca sangramentos e recupera saúde."),
        ItemDef("splint", "Tala Ortopédica", ItemCategory.MEDICAL, 0.35f, healthRestore = 8f, curesFracture = true, description = "Imobiliza e trata fraturas para restaurar mobilidade."),
        ItemDef("antirad", "Pílulas Antirradiação", ItemCategory.MEDICAL, 0.1f, rarity = ItemRarity.RARE, radiationReduce = 45f, curesInfection = true, description = "Reduz radiação acumulada e combate infecções."),
        ItemDef("medkit", "Kit Médico Completo", ItemCategory.MEDICAL, 0.6f, rarity = ItemRarity.RARE, healthRestore = 68f, curesBleed = true, curesInfection = true, curesPoison = true, curesFracture = true, description = "Tratamento avançado completo para ferimentos graves."),
        ItemDef("axe", "Machado Improvisado", ItemCategory.TOOL, 1.8f, 100, ItemRarity.UNCOMMON, meleeDamage = 26f, harvestBonus = 1.8f, description = "Aumenta coleta de madeira e dano corpo a corpo."),
        ItemDef("spear", "Lança de Sucata", ItemCategory.TOOL, 1.5f, 90, ItemRarity.UNCOMMON, meleeDamage = 34f, harvestBonus = 1.3f, description = "Arma de alcance médio para enfrentar infectados."),
        ItemDef("pickaxe", "Picareta Tática", ItemCategory.TOOL, 2.1f, 120, ItemRarity.UNCOMMON, meleeDamage = 24f, harvestBonus = 2.0f, description = "Otimizada para quebrar rochas e pilhas de sucata."),
        ItemDef("fishing_rod", "Vara de Pesca", ItemCategory.TOOL, 0.8f, 80, ItemRarity.COMMON, meleeDamage = 6f, description = "Dobra a chance e o rendimento ao pescar no Lago Contaminado."),
        ItemDef("bow", "Arco Improvisado", ItemCategory.TOOL, 1.3f, 90, ItemRarity.UNCOMMON, meleeDamage = 8f, rangedDamage = 38f, ammoItemId = "arrow", projectileSpeed = 28f, description = "Arma silenciosa à distância. Usa Flechas."),
        ItemDef("arrow", "Flecha de Madeira", ItemCategory.TOOL, 0.08f, 100, ItemRarity.COMMON, description = "Munição para o Arco Improvisado."),
        ItemDef("pistol", "Pistola 9mm", ItemCategory.TOOL, 1.1f, 120, ItemRarity.RARE, meleeDamage = 10f, rangedDamage = 52f, ammoItemId = "ammo", projectileSpeed = 44f, description = "Arma de fogo poderosa encontrada no Bunker ou fabricada na Bancada."),
        ItemDef("ammo", "Munição 9mm", ItemCategory.TOOL, 0.05f, 100, ItemRarity.UNCOMMON, description = "Projéteis para a Pistola 9mm."),
        ItemDef("rad_mask", "Máscara Antirradiação", ItemCategory.EQUIPMENT, 0.9f, 150, ItemRarity.RARE, radMitigation = 0.72f, description = "Reduz em 72% a exposição à radiação ambiental."),
        ItemDef("backpack", "Mochila Reforçada", ItemCategory.EQUIPMENT, 1.2f, rarity = ItemRarity.RARE, carryBonusKg = 18f, description = "Aumenta a capacidade de carga de 25 kg para 43 kg."),
    ).associateBy { it.id }

    val techTree: List<TechNode> = listOf(
        TechNode(
            id = "tech_solar",
            name = "Energia Solar",
            description = "Capta luz solar durante o dia para alimentar a base sem gastar combustível.",
            cost = listOf(RecipeIngredient("scrap", 4), RecipeIngredient("blueprint", 1)),
            unlocksLabel = "Libera: Painel Solar",
        ),
        TechNode(
            id = "tech_battery",
            name = "Armazenamento Elétrico",
            description = "Baterias industriais acumulam energia excedente para operar à noite.",
            cost = listOf(RecipeIngredient("scrap", 4), RecipeIngredient("radio_chip", 1)),
            unlocksLabel = "Libera: Bateria Industrial",
        ),
        TechNode(
            id = "tech_floodlight",
            name = "Defesa Luminosa",
            description = "Holofotes de alta potência iluminam o acampamento e repelem predadores noturnos.",
            cost = listOf(RecipeIngredient("wood", 3), RecipeIngredient("scrap", 3)),
            unlocksLabel = "Libera: Torre de Holofote",
        ),
        TechNode(
            id = "tech_medkit_adv",
            name = "Medicina Avançada",
            description = "Permite fabricar o Kit Médico Completo para tratar todas as condições graves.",
            cost = listOf(RecipeIngredient("herb", 3), RecipeIngredient("blueprint", 1)),
            unlocksLabel = "Libera: Kit Médico Completo",
        ),
        TechNode(
            id = "tech_mechanics",
            name = "Engenharia Veicular",
            description = "Otimiza manutenção de picapes e motos encontradas pelo mundo.",
            cost = listOf(RecipeIngredient("scrap", 5), RecipeIngredient("fuel", 1)),
            unlocksLabel = "Libera: Kit de Reparo",
        ),
    )

    val recipes: List<CraftingRecipe> = listOf(
        CraftingRecipe("craft_bandage", "bandage", 2, listOf(RecipeIngredient("herb", 2)), ItemCategory.MEDICAL),
        CraftingRecipe("craft_splint", "splint", 1, listOf(RecipeIngredient("wood", 2), RecipeIngredient("herb", 1)), ItemCategory.MEDICAL),
        CraftingRecipe("craft_clean_water", "clean_water", 1, listOf(RecipeIngredient("dirty_water", 1), RecipeIngredient("wood", 1)), ItemCategory.WATER),
        CraftingRecipe("craft_cooked_meat", "cooked_meat", 1, listOf(RecipeIngredient("raw_meat", 1), RecipeIngredient("wood", 1)), ItemCategory.FOOD),
        CraftingRecipe("craft_cooked_fish", "cooked_fish", 1, listOf(RecipeIngredient("raw_fish", 1), RecipeIngredient("wood", 1)), ItemCategory.FOOD),
        CraftingRecipe("craft_boiled_egg", "boiled_egg", 2, listOf(RecipeIngredient("egg", 2), RecipeIngredient("wood", 1)), ItemCategory.FOOD),
        CraftingRecipe("craft_antirad", "antirad", 1, listOf(RecipeIngredient("herb", 3), RecipeIngredient("clean_water", 1)), ItemCategory.MEDICAL),
        CraftingRecipe("craft_medkit", "medkit", 1, listOf(RecipeIngredient("bandage", 2), RecipeIngredient("antirad", 1)), ItemCategory.MEDICAL, requiredTechId = "tech_medkit_adv", requiresWorkbench = true),
        CraftingRecipe("craft_repair_kit", "repair_kit", 1, listOf(RecipeIngredient("scrap", 4), RecipeIngredient("fuel", 1)), ItemCategory.TOOL, requiredTechId = "tech_mechanics", requiresWorkbench = true),
        CraftingRecipe("craft_axe", "axe", 1, listOf(RecipeIngredient("wood", 3), RecipeIngredient("stone", 2)), ItemCategory.TOOL),
        CraftingRecipe("craft_pickaxe", "pickaxe", 1, listOf(RecipeIngredient("wood", 2), RecipeIngredient("scrap", 3)), ItemCategory.TOOL),
        CraftingRecipe("craft_spear", "spear", 1, listOf(RecipeIngredient("wood", 3), RecipeIngredient("scrap", 2)), ItemCategory.TOOL),
        CraftingRecipe("craft_fishing_rod", "fishing_rod", 1, listOf(RecipeIngredient("wood", 2), RecipeIngredient("scrap", 1)), ItemCategory.TOOL),
        CraftingRecipe("craft_bow", "bow", 1, listOf(RecipeIngredient("wood", 4), RecipeIngredient("scrap", 1)), ItemCategory.TOOL),
        CraftingRecipe("craft_arrow", "arrow", 5, listOf(RecipeIngredient("wood", 2), RecipeIngredient("stone", 1)), ItemCategory.TOOL),
        CraftingRecipe("craft_pistol", "pistol", 1, listOf(RecipeIngredient("scrap", 8), RecipeIngredient("radio_chip", 1)), ItemCategory.TOOL, requiresWorkbench = true),
        CraftingRecipe("craft_ammo", "ammo", 6, listOf(RecipeIngredient("scrap", 2), RecipeIngredient("fuel", 1)), ItemCategory.TOOL, requiresWorkbench = true),
        CraftingRecipe("craft_rad_mask", "rad_mask", 1, listOf(RecipeIngredient("scrap", 4), RecipeIngredient("herb", 2), RecipeIngredient("fuel", 1)), ItemCategory.EQUIPMENT, requiresWorkbench = true),
        CraftingRecipe("craft_backpack", "backpack", 1, listOf(RecipeIngredient("wood", 4), RecipeIngredient("scrap", 4)), ItemCategory.EQUIPMENT, requiresWorkbench = true),
    )

    val tradeOffers: List<TradeOffer> = listOf(
        TradeOffer("tr_water", "scrap", 2, "clean_water", 2, reputationGain = 4),
        TradeOffer("tr_food", "wood", 3, "canned_food", 1, reputationGain = 4),
        TradeOffer("tr_antirad", "herb", 3, "antirad", 1, reputationGain = 6),
        TradeOffer("tr_chip", "fuel", 1, "radio_chip", 2, reputationGain = 7),
        TradeOffer("tr_blueprint", "scrap", 6, "blueprint", 1, reputationGain = 10, requiredReputation = 15),
        TradeOffer("tr_repair", "scrap", 4, "repair_kit", 1, reputationGain = 6),
    )

    fun get(id: String): ItemDef? = items[id]

    fun totalWeight(inventory: List<InventorySlot>): Float =
        inventory.sumOf { slot -> ((items[slot.itemId]?.weightKg ?: 0.5f) * slot.quantity).toDouble() }.toFloat()

    fun reputationTitle(rep: Int): String = when {
        rep >= 60 -> "Líder da Comunidade"
        rep >= 30 -> "Aliado Confiável"
        rep >= 15 -> "Colaborador"
        else -> "Desconhecido"
    }
}
