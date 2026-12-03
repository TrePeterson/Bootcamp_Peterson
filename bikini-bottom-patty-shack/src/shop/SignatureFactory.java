package shop;

import shop.KrustyKrab.KrustyKrabSignatureFactory;

import java.util.List;

/** Creates the signature recipes for one restaurant's menu. */
public interface SignatureFactory {
    List<Signature> createSignatures(Menu menu);

    static SignatureFactory forRestaurant(Restaurant restaurant) {
        return switch (restaurant) {
            case KRUSTY_KRAB -> new KrustyKrabSignatureFactory();
            case CHUM_BUCKET -> new ChumBucketSignatureFactory();
        };
    }
}
