package com.dreamedge.usewhatyouhave.data.seed

/**
 * The one entry point `:app` uses to trigger seeding. Wrapping the seeder keeps
 * `CatalogueSeeder` and its DTOs internal to `:data` — the app layer only knows that
 * something needs importing, not what shape it is on disk.
 */
class SeedCatalogueUseCase internal constructor(
    private val seeder: CatalogueSeeder,
) {
    /** Cheap no-op once the bundled content version has already been imported. */
    suspend operator fun invoke() = seeder.seedIfNeeded()
}
