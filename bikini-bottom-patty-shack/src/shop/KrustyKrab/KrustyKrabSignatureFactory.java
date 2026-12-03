package shop.KrustyKrab;

import shop.Menu;
import shop.Signature;
import shop.SignatureFactory;

import java.util.List;

import static shop.Signature.recipePortions;

public final class KrustyKrabSignatureFactory implements SignatureFactory {
    @Override
    public List<Signature> createSignatures(Menu menu) {
        return List.of(
                new Signature("Classic Krabby Patty", "Krabby patty, cheddar, lettuce, pickles and secret sauce.",
                        "Bun", menu.buns(), "Classic Sesame", "Toast the bun",
                        recipePortions(menu, "Krabby Patty", "Cheddar", "Lettuce", "Pickles", "Secret Sauce"), true),
                new Signature("Double Krabby Patty", "Double Krabby patty and double cheddar with pickles and ketchup.",
                        "Bun", menu.buns(), "Coral Brioche", "Toast the bun",
                        recipePortions(menu, "Krabby Patty", "Krabby Patty", "Cheddar", "Cheddar", "Pickles", "Ketchup"), true),
                new Signature("Kelp Garden Burger", "Crispy kelp patty, tomato, shredded kelp and mustard.",
                        "Bun", menu.buns(), "Kelp Bun", "Toast the bun",
                        recipePortions(menu, "Crispy Kelp Patty", "Tomato", "Shredded Kelp", "Mustard"), true));
    }
}
