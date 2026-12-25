package com.example.ieaeassembler.recipe;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Server-wide read-only catalog shared by terminals and crafting providers. */
public final class BlueprintLibrary {
    private static final Object LOCK = new Object();
    private static volatile Map<String, BlueprintRecipeSnapshot> snapshots = Collections.emptyMap();
    private static volatile long revision;

    private BlueprintLibrary() {
    }

    public static void refresh() {
        Map<String, BlueprintRecipeSnapshot> next = new LinkedHashMap<String, BlueprintRecipeSnapshot>();
        for (String category : BlueprintCraftingRecipe.recipeList.keySet()) {
            for (BlueprintCraftingRecipe recipe : BlueprintCraftingRecipe.recipeList.get(category)) {
                BlueprintRecipeSnapshot snapshot = BlueprintRecipeFactory.snapshot(recipe);
                if (BlueprintRecipeFactory.isSupported(recipe, snapshot)) {
                    next.put(snapshot.getRecipeKey(), snapshot);
                }
            }
        }
        synchronized (LOCK) {
            snapshots = Collections.unmodifiableMap(next);
            revision++;
        }
    }

    public static List<BlueprintRecipeSnapshot> all() {
        return Collections.unmodifiableList(new ArrayList<BlueprintRecipeSnapshot>(snapshots.values()));
    }

    public static BlueprintRecipeSnapshot get(String recipeKey) {
        return snapshots.get(recipeKey);
    }

    public static long getRevision() {
        return revision;
    }
}
