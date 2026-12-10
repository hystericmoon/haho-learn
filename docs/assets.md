# Asset list (for Nano Banana)

## Rules for every image
- NO eyes and NO facial features on any human or animal. Faces are a smooth, blank shape. Emotion comes from body pose, arms, posture and colour only.
- Nano Banana often adds eyes anyway: reject and regenerate, never retouch "a little".
- Women and girls: modest clothing, hijab by default.

## How to keep it consistent
1. Generate the character sheet (C1) first. Pick the best result.
2. Attach that image as the reference for every pose, so it stays the same character.
3. Export PNG, 2048 px on the long side, plain white background. I remove backgrounds, vectorize (vtracer) where needed, and convert to WebP for the app.

## Shared style (paste at the start of every prompt)
> Flat vector children's book illustration. Thick uniform dark purple outlines (#2A1B4A, about 3 px at 1024 px). Flat pastel fills only from this palette: peach #FFB38A, sky #8FD3FF, pink #FF9AA8, mint #9BE3B0, lilac #C8B6FF, butter #FFE08A, sun yellow #FFD84D, green #3DBE7E, orange #FF7A45. Small hard offset shadow down-right in #2A1B4A. No gradients, no textures, no text. Faceless: characters have no eyes, no mouth, no nose; the face is a smooth blank shape. Plain white background, centered, full body visible.

## Characters
| ID | What | Count | Prompt (after shared style) |
|---|---|---|---|
| C1 | Komo mascot: character sheet | 1 | A small chubby young komodo dragon, rounded body, green #3DBE7E, an orange #FF7A45 spiky crest along its back, short tail, stubby limbs. Front, side and back view on one sheet. Faceless head. |
| C2 | Komo poses | 10 | Same character as the reference. One pose per image: idle standing; waving; jumping and cheering with arms up; thinking (hand at chin, head tilted); pointing right; reading an open book; holding a pencil like a sword; sitting slumped (try again); hugging a big sticker; sleeping curled up. |
| C3 | Kid cast: character sheet | 1 | Five Indonesian primary-school kids in red-and-white SD uniform, standing in a row: Dimas (boy, short black hair), Aisyah (girl, white hijab), Ketut (Balinese boy, udeng headband), Butet (girl, hijab, glasses), Nabila (girl, hijab, backpack). Faceless. |
| C4 | Kid poses | 4 × 5 = 20 | Same kid as the reference, one per image: walking with backpack; raising hand; sitting at a desk writing; sharing food with a friend (2 kids). |
| C5 | Adults | 3 × 3 = 9 | Bu Guru Sari (teacher, hijab, batik blouse), Ayah (father, peci cap), Bunda (mother, hijab). Poses: standing; explaining with a hand gesture; sitting. Faceless. |

## Scenes (story backgrounds, landscape 16:9, no characters)
| ID | Scene |
|---|---|
| S1 | SD classroom: blackboard, wooden desks, Garuda Pancasila poster, flag |
| S2 | School yard with flagpole and a big tree |
| S3 | Living room at home, carpet, low table |
| S4 | Kampung street with houses and a warung |
| S5 | Traditional market stalls with fruit |
| S6 | Rice field with mountains |
| S7 | Beach with a fishing boat |
| S8 | Mosque courtyard |
| S9 | City park with a playground |
| S10 | School library |

Prompt: "<shared style> Wide landscape background scene for a children's story: <scene>. No people, no animals. Leave the lower third fairly empty so characters can stand there."

## Stickers (rewards, square, white die-cut border)
Prompt: "<shared style> A die-cut sticker with a thick white border around the shape: <item>. Faceless if it is an animal."
| Album | Items (10 each) |
|---|---|
| Fauna Nusantara | komodo, orangutan, cendrawasih (bird of paradise), badak Jawa, gajah Sumatra, anoa, tarsius, penyu, jalak Bali, harimau Sumatra |
| Makanan | rendang, sate, nasi goreng, klepon, martabak, es cendol, pempek, soto, gado-gado, kue lapis |
| Alat Musik | angklung, gamelan, sasando, kolintang, tifa, kendang, suling, rebana, gong, calung |
| Tempat | Borobudur, Monas, Danau Toba, Raja Ampat, Gunung Bromo, Jam Gadang, Rumah Gadang, Tana Toraja, Lawang Sewu, Pulau Komodo |

## UI illustrations
| ID | What |
|---|---|
| U1 | Empty state: open backpack with nothing inside |
| U2 | Treasure chest, closed and open (2 images) |
| U3 | Sticker album book, closed |
| U4 | First-run welcome: Komo holding a sign (sign left blank) |
| U5 | Parent area: a padlock with a key |
| U6 | Offline / take a break: Komo sleeping under a tree |

## I draw these myself in code (do not generate)
Subject icons, nav icons, math manipulatives (base-ten blocks, fraction bars, number line, clock, coins), progress bars, confetti, buttons. They must be crisp, small and animatable.

## Total
About 44 character images, 10 scenes, 40 stickers, 7 UI images. Start with C1 → C2 → U4: that's enough for the vertical slice.
