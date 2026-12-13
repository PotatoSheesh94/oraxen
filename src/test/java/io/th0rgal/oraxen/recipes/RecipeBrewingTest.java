package io.th0rgal.oraxen.recipes;

import io.papermc.paper.potion.PotionMix;
import io.th0rgal.oraxen.OraxenPlugin;
import io.th0rgal.oraxen.recipes.loaders.BrewingLoader;
import io.th0rgal.oraxen.recipes.loaders.RecipeLoader;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RecipeBrewingTest {
    @Test
    void testsEachBottleWithoutMutatingTheReagent() {
        ItemStack bottle = item(Material.POTION);
        ItemStack other = item(Material.SPLASH_POTION);
        ItemStack reagent = item(Material.REDSTONE);
        RecipeBrewing recipe = recipe("one");

        assertTrue(recipe.matches(bottle, reagent));
        assertFalse(recipe.matches(other, reagent));
        assertTrue(recipe.matches(bottle, reagent));
        assertFalse(recipe.matches(bottle, null));
        verify(reagent, never()).setAmount(anyInt());
        verify(bottle, never()).setAmount(anyInt());
    }

    @Test
    void reloadAndClearOnlyRemoveOwnedKeysAndCancellationKeepsLiveRecipes() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            List<NamespacedKey> removed = new ArrayList<>();
            bukkit.when(() -> Bukkit.addRecipe(any(Recipe.class))).thenReturn(true);
            bukkit.when(() -> Bukkit.removeRecipe(any(NamespacedKey.class))).thenAnswer(call -> {
                removed.add(call.getArgument(0));
                return true;
            });
            try {
                BrewingLoader.beginReload();
                BrewingLoader.register(recipe("first"));
                bukkit.verify(() -> Bukkit.addRecipe(any(Recipe.class)), never());
                assertTrue(removed.isEmpty());
                BrewingLoader.finishReload();
                BrewingLoader.beginReload();
                BrewingLoader.register(recipe("cancelled"));
                BrewingLoader.cancelReload();
                assertTrue(removed.isEmpty());

                BrewingLoader.beginReload();
                BrewingLoader.register(recipe("second"));
                BrewingLoader.finishReload();
                BrewingLoader.clear();
                assertEquals(List.of(key("first"), key("second")), removed);
                bukkit.verify(() -> Bukkit.addRecipe(any(Recipe.class)), times(2));
                bukkit.verify(() -> Bukkit.removeRecipe(any(NamespacedKey.class)), times(2));
                bukkit.verify(Bukkit::getPotionBrewer, never());
            } finally {
                BrewingLoader.clear();
            }
        }
    }

    @Test
    void rejectedReloadRestoresPreviousMixesAndRemovesPartiallyAddedMixes() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            Map<NamespacedKey, Recipe> live = new LinkedHashMap<>();
            bukkit.when(() -> Bukkit.addRecipe(any(Recipe.class))).thenAnswer(call -> {
                Recipe recipe = call.getArgument(0);
                if (((Keyed) recipe).getKey().equals(key("rejected"))) throw new IllegalArgumentException("rejected");
                live.put(recipe.getKey(), recipe);
                return true;
            });
            bukkit.when(() -> Bukkit.removeRecipe(any(NamespacedKey.class))).thenAnswer(call -> {
                live.remove(call.getArgument(0));
                return true;
            });
            try {
                BrewingLoader.beginReload();
                BrewingLoader.register(recipe("original"));
                BrewingLoader.finishReload();
                BrewingLoader.beginReload();
                BrewingLoader.register(recipe("partial"));
                BrewingLoader.register(recipe("rejected"));
                assertThrows(IllegalArgumentException.class, BrewingLoader::finishReload);
                assertEquals(List.of(key("original")), new ArrayList<>(live.keySet()));
            } finally {
                BrewingLoader.clear();
            }
        }
    }

    @Test
    void brokenEditKeepsThePreviousMixWhenRecipesAreNotReset() {
        OraxenPlugin plugin = mock(OraxenPlugin.class);
        when(plugin.getName()).thenReturn("Oraxen");
        when(plugin.namespace()).thenReturn("oraxen");
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
             MockedStatic<OraxenPlugin> plugins = mockStatic(OraxenPlugin.class)) {
            plugins.when(OraxenPlugin::get).thenReturn(plugin);
            Map<NamespacedKey, Recipe> live = new LinkedHashMap<>();
            bukkit.when(() -> Bukkit.addRecipe(any(Recipe.class))).thenAnswer(call -> {
                Recipe recipe = call.getArgument(0);
                live.put(recipe.getKey(), recipe);
                return true;
            });
            bukkit.when(() -> Bukkit.removeRecipe(any(NamespacedKey.class))).thenAnswer(call -> {
                live.remove(call.getArgument(0));
                return true;
            });
            try {
                BrewingLoader.beginReload();
                BrewingLoader.register(recipe("edited"));
                BrewingLoader.finishReload();
                RecipeLoader.beginRegistrationPass(false);
                BrewingLoader.beginReload();
                BrewingLoader broken = new BrewingLoader(new YamlConfiguration().createSection("edited"));
                assertThrows(IllegalArgumentException.class, broken::registerRecipe);
                broken.retainPreviousVersion();
                assertDoesNotThrow(new BrewingLoader(new YamlConfiguration().createSection("bad recipe"))::retainPreviousVersion);
                BrewingLoader.finishReload();
                assertEquals(List.of(key("edited")), new ArrayList<>(live.keySet()));
            } finally {
                RecipeLoader.cancelRegistrationPass();
                BrewingLoader.clear();
            }
        }
    }

    private static NamespacedKey key(String name) { return new NamespacedKey("oraxen", name); }

    private static RecipeBrewing recipe(String name) {
        return new RecipeBrewing(key(name), PotionMix.createPredicateChoice(item -> item.getType() == Material.POTION),
                PotionMix.createPredicateChoice(item -> item.getType() == Material.REDSTONE), item(Material.DIAMOND));
    }

    private static ItemStack item(Material material) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);
        when(item.getAmount()).thenReturn(1);
        when(item.clone()).thenReturn(item);
        when(item.isEmpty()).thenReturn(false);
        return item;
    }
}
