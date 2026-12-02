# ElementalSkills

Element based skills for Paper 1.21.x servers (Java 21).

## Elements and skills
| Element | Skill 1 (Lv1) | Skill 2 (Lv5) | Skill 3 (Lv10) |
|---|---|---|---|
| Fire | Fireball | Flame Nova | Meteor Strike |
| Water | Water Jet | Healing Rain | Tidal Wave |
| Earth | Stone Spike | Earth Shield | Quake |
| Thunder | Lightning Strike | Chain Lightning | Thunder Dash |
| Wind | Gust | Wind Leap | Cyclone |

## Getting an element
* **New players** automatically get a random element a few seconds after joining, with a spinning
  slot-machine animation on their screen that slows down and lands on the result. They also receive the wand.
* **Admins** control who gets what:
  * `/element admin give <player> <element|random>` - give an element with the spin animation
  * `/element admin roll <player>` - re-roll a random element (resets their XP)
  * `/element admin set <player> <element>` - set instantly, no animation
  * `/element admin reset|xp|mana|wand <player>`, `/element admin reload`
* Players can only pick their own element if you set `allow-self-choose: true` in config.yml.
* Odds per element can be changed under `join-roll.weights`.

## How to play
1. Get your Elemental Wand (blaze rod) - it is given automatically after the animation (or `/element wand`).
2. Hold the wand: **Right-click** = cast skill, **Left-click** = switch skill.
3. Casting costs mana and has a cooldown. Casting gives XP; levels make skills stronger and unlock new skills.
4. `/element info`, `/element skills`, `/element select <1-3>`, `/element wand`

Admin (permission `elementalskills.admin`): `/element admin set|reset|xp|mana|reload`

## How to get the .jar (no coding)
### Easiest: GitHub builds it for you
1. Create a free account on github.com and make a new repository.
2. Upload ALL files from this folder (drag and drop, keep the folder structure; the `.github` folder must be included).
3. Open the **Actions** tab, wait for "Build plugin" to finish (about a minute).
4. Click the finished run, download **ElementalSkills** under Artifacts, unzip it -> `ElementalSkills.jar`.
5. Put the jar into your server's `plugins` folder and restart.

### Or on your own PC
Install JDK 21 and Maven, open a terminal in this folder and run `mvn package`.
The plugin appears at `target/ElementalSkills.jar`.
