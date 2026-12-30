package com.example.game

/**
 * The exact 15 fish facts discovered via floating bottles and stored in the Fact Book.
 */
object FishFacts {
  data class Entry(
    val speciesId: String,
    val speciesName: String,
    val fact: String,
  )

  val ALL: List<Entry> = listOf(
    Entry("guppy", "Guppy", "Guppies give birth to live young."),
    Entry("goldfish", "Goldfish", "Goldfish can remember things for months."),
    Entry("molly", "Molly", "Mollies can adapt to slightly salty water."),
    Entry("platy", "Platy", "Platies give birth to live young instead of laying eggs."),
    Entry("zebra_danio", "Zebra Danio", "Zebra danios can regrow damaged heart tissue."),
    Entry("betta", "Betta", "Bettas can gulp air from the surface."),
    Entry("angelfish", "Angelfish", "Angelfish belong to the cichlid family."),
    Entry("pearl_gourami", "Pearl Gourami", "Male pearl gouramis build nests of bubbles."),
    Entry("ram_cichlid", "Ram Cichlid", "Ram cichlids come from Venezuela and Colombia."),
    Entry("clownfish", "Clownfish", "Clownfish are born male, and some later become female."),
    Entry("discus", "Discus", "Young discus feed on mucus from their parents' skin."),
    Entry("koi", "Koi", "Koi can live for decades."),
    Entry("flowerhorn", "Flowerhorn", "Flowerhorns are hybrids bred by people."),
    Entry("oscar", "Oscar", "Oscars can learn to recognize their owners."),
    Entry("arowana", "Arowana", "Arowanas can leap from the water to catch insects."),
  )

  private val BY_ID: Map<String, Entry> = ALL.associateBy { it.speciesId }

  fun bySpeciesId(speciesId: String): Entry? = BY_ID[speciesId]

  fun parseUnlockedIds(csv: String): Set<String> {
    if (csv.isBlank()) return emptySet()
    return csv.split(',')
      .map { it.trim() }
      .filter { it.isNotEmpty() && BY_ID.containsKey(it) }
      .toSet()
  }

  fun encodeUnlockedIds(ids: Set<String>): String =
    ALL.map { it.speciesId }.filter { it in ids }.joinToString(",")

  /** Prefers an undiscovered fact; once all 15 are unlocked, picks any fact. */
  fun pickNextFact(unlockedIds: Set<String>): Entry {
    val locked = ALL.filterNot { it.speciesId in unlockedIds }
    return if (locked.isNotEmpty()) locked.random() else ALL.random()
  }
}
