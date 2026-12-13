package com.example.nullvault.utils

/** Common English words for passphrases: lowercase, 3-10 letters, no duplicates. */
internal object PassphraseWords {
    val words: List<String> = """
        able acid acorn acoustic acre actor adapt admiral adobe agent agile aisle alarm album alert alien
        alley alloy almond alpha amber amigo ample anchor angel anger angle ankle antler apple apricot
        apron arch archer arena argue armada armor army aroma arrow artery artist ashes aspen atlas atom
        attic audio aunt autumn avid avocado awake award axis bacon badge badger bagel baker ballad balloon
        balmy bamboo banjo banner barley barn baron barrel basil basin basket batch beach beacon beard
        beast beaver beetle bench berry bike birch biscuit bison blade blank blanket blaze blend bliss
        block bloom blossom blue blunt board boat bonfire bonus boost booth boots bored bottle boulder
        bounce bowl bracelet brain brand brass brave bread breeze brick bridge brief bright brisk brook
        broom brown brush bubble bucket buddy buffalo bugle build bulb bundle bunny burrow burst butter
        button buzzard cabbage cabin cable cactus cadet cake caliber camel camera camp camper canal candle
        candy canoe canvas canyon capsule caramel cardinal cargo carousel carpet carrot carton cascade
        cashew castle catalog catch caviar cedar ceiling cello cereal chalk chant chapel charm chart chase
        cheddar cheek cheer cherry chess chestnut chicken chief chili chimney chip chirp choir chord chorus
        chrome cider cinema cinnamon circle circus citrus civic clam clap clarinet clay clerk cliff climb
        climber clock cloud clover coach coast cobalt cobra cocoa coconut comet compass condor cookie
        copper coral cord corn cosmic cottage cotton couch cougar cousin cover coyote cozy crab craft crane
        crash crate crayon cream creek crest cricket crimson crisp crow crown crumb crust crystal cube
        cupcake cupid curl curve custard cycle cyclone dagger daisy damsel dance dancer dawn decal decor
        delta denim depot desert desk dial diamond diary dice diner dingo dinner disco diver dock
        dodge dolphin dome domino donut door dove dragon dragonfly drama dream dress drift drill drizzle
        drum dumpling dune dusk dust eagle earth easel echo eclipse edge eel eggplant elbow elder elephant
        elevator elm ember emerald emery empty engine enjoy entry envoy epic equal erase error essay ether
        evening event exact exile exit fable fabric falafel falcon fancy fang farm fault feast feather
        fence fern ferret ferry fever fiber fiddle field fiesta fig film finch fiord firefly fjord flag
        flame flamingo flannel flash flask fleet flint float flock flood flora flour flute foam focus foggy
        folk forest forge fork fortune fossil fountain fox frame freckle fresh frog frost fruit fudge fungi
        gadget galaxy gale gallery garden garlic garnet gate gauge gazelle gecko gem genie gerbil geyser
        ghost giant ginger giraffe glacier glad glade glass glide globe glove glow goat goblet gold golf
        gondola goose gopher gorge grace grain granite grape graph grass gravel gravy great green grid
        griffin grill grin grizzly groove group grove guard guava guest guide guitar gulf gully guppy gust
        gypsum habit halibut hammer hamper hamster harbor harmony harp harvest hatch hatchet haven hawk
        hazel heart heather helmet hemlock herald heron hickory highway hiker hill hinge hippo hobby holly
        honey hood hook hope horizon horn hornet horse hotel hound house hover humor hunch husky hut hymn
        iceberg icon idea igloo iguana image impala inch index indigo inlet input insect iris iron island
        ivory ivy jacket jade jaguar jam jasmine javelin jazz jelly jersey jewel jigsaw jog joke jolly
        journey judge juggler juice jumbo jungle juniper kangaroo kayak kebab kernel kestrel kettle key
        kingdom kiosk kite kitten kiwi knack knee knife knob koala label ladder lagoon lake lamb lamp lance
        lantana lantern lasagna laser latch lattice lava lavender lawn layer leaf ledge legend lemon lens
        lettuce level lever lichen lighthouse lily lime linen lion liquid lizard llama lobby lobster locket
        locust lodge logic lotus lucky lullaby lunar lunch lyric magic magnet magnolia mammoth mandolin
        mango manor mantis maple marble march marigold marina market marmot marsh mask meadow medal meerkat
        melody melon memo mentor merit mermaid mesa metal meteor mild mill mimic mimosa minnow mint mirror
        mist mitten mittens mocha model mole monk monsoon moose morning mosaic mosquito moss motor mound
        mountain mouse mouth movie muffin mule mural music mustang mustard myth nacho napkin narwhal navy
        nebula nectar needle nest nickel noble nomad noodle north notch novel nugget nutcracker nutmeg
        oasis oat obelisk ocean octave octopus olive omega onion opal opera orange orbit orchard orchid
        organ origami ostrich otter outer outpost oval oven owl oxide oyster paddle pagoda paint palace
        palm panda panel panic papaya paper paprika parade parcel park parrot parsley party pasta patch
        path patio peach peacock peak peanut pearl pebble pecan pedal pelican penguin penny pepper
        peppermint perch pet petal pheasant piano piccolo pickle picnic pier pigeon pillow pilot pine
        pinecone pinto pioneer pipe pirate pistachio pixel pizza plain plane planet plank plankton platypus
        plaza pliers plot plum plume plush pocket poem poet polar polka pond pony popcorn poppy porch
        porcupine portal potato pouch powder prairie pretzel primrose prism prize prong proud pudding
        puddle puffin pulse puma pumpkin pupil puppy purple puzzle pyramid quail quake quarry quartz queen
        quest quick quiet quill quilt quiz quokka rabbit raccoon radar radio radish raft rain raisin rally
        ramp ranch range rapid rapids raspberry raven razor reef reindeer relay relic remedy rhino rhyme
        ribbon rice riddle ridge rifle ring ripple river road robin robot robotic rocket rodeo roof rookie
        room rope rose rosemary rotor rough round route rover royal ruby rudder rug ruler rumble runway
        rustic sable saddle safari saffron saga sage sail salad salmon salsa salt sand sandal sapphire
        sardine satin sauce sauna savvy scale scallop scarf scenic scoop scooter scout scroll seagull
        seahorse seal season sector seed sensor sequel sequoia shade shadow shamrock shark shed shelf shell
        sherpa shield shine ship shore shrimp shrub sienna signal silk silver siren sketch skier skull
        skylark slate sled sleet slice slope sloth smile smoke snack snail snake snapper snow snowflake
        soap soccer socket sofa solar sonic sorbet sound soup spade spark sparrow sphere spice spider
        spinach spire spoke sponge spoon sport spray spring sprout spruce squad squid squirrel stable stage
        stamp star starfish statue steam steel stem stereo stew stick stingray stone stool storm story
        stove straw stream street stripe strudel studio sugar suite summit sun sunbeam sunflower sunny surf
        swallow swamp swan sweet swift swing switch sycamore symbol syrup table tablet tack taco tadpole
        talent tamarind tangerine tango tank tapir target tavern teacup teapot telescope tempo tennis tent
        thimble thistle thorn thread throne thumb thunder tiger tile timber tinsel toast toboggan tomato
        tonic topaz torch tornado totem toucan tower toy track trail train tram trek tribe trick trio
        trophy trout truck trumpet tugboat tulip tuna tundra tunnel turkey turnip turtle tusk tutor twig
        twilight twin typhoon ukulele ultra umbra umpire uncle unicorn union unit upland upper urban urge
        usher utmost valley valve vanilla vapor vase vault velcro velvet vendor venom venue verse vessel
        vest vial video viking villa vine violet violin viper visor vista vivid vocal volcano voyage
        vulture wafer wagon walnut walrus waltz wand warbler warm wasp water waterfall wave wax weasel
        weave wedge whale wheat wheel whisk whistle wick widget wildcat willow wind windmill window wing
        winter wisteria wizard wolf wombat wonder wood woodland woven wrench yacht yardstick yarn yeast
        yodel yogurt young yoyo zebra zenith zeppelin zero zest zigzag zinc zipper zone zoom
    """.trim().split(Regex("\\s+"))
}
