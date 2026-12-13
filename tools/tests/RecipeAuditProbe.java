import net.minecraft.core.registries.BuiltInRegistries;

/** Print real registered PRIM item IDs; the audit script joins these with resources. */
class RecipeAuditProbe {
    public static void main(String[] args) throws Exception {
        GoldenAppleHistoryProbe.register();
        BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> id.getNamespace().equals("relict"))
                .sorted().forEach(id -> System.out.println("PRIM_ITEM:" + id));
    }
}
