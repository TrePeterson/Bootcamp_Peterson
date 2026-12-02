package shop;

import java.util.List;

import static shop.Signature.recipePortions;

final class ChumBucketSignatureFactory implements SignatureFactory {
    @Override
    public List<Signature> createSignatures(Menu menu) {
        return List.of(
                new Signature("Chumstick", "Skewered chum rolled in crispy garlic and brushed with chum glaze.",
                        "Serving", List.of("Bamboo skewer", "Kelp wrap", "Paper boat", "Chum cup"),
                        "Bamboo skewer", "Char the edges",
                        recipePortions(menu, "Skewered Chum", "Crispy Garlic", "Chum Glaze")),
                new Signature("Chum Nuggets", "Crispy chum nuggets with Plankton Sauce for dipping.",
                        "Coating", List.of("Kelp crumbs", "Cracked pepper", "Corn crunch", "Spicy sea salt"),
                        "Kelp crumbs", "Double-fry the nuggets",
                        recipePortions(menu, "Crispy Chum Nuggets", "Plankton Sauce")),
                new Signature("Chumwich", "Smoked chum, smoked gouda, purple cabbage and smoky mustard on rye.",
                        "Roll", menu.buns(), "Midnight Rye", "Grill the roll",
                        recipePortions(menu, "Smoked Chum", "Smoked Gouda", "Purple Cabbage", "Smoky Mustard"), true));
    }
}
