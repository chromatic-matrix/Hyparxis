"""Prompts for plan items 2-4, first part: nine Egyptian gods, 28 Moon mansion images (Agrippa, as given in Skinner's tables H45-46), guardians, Mercury and the Moon."""
import sys
H='''TEMPLE STATUES, SET 1: 41 PIECES FOR GOOGLE FLOW OR HUGGING FACE
Paste THE STANDARD once, then one piece at a time.

THE STANDARD
One complete sacred statue, alone, photographed in a museum at eye level, seen straight from the front, whole from top to base with dark space round it. Hyperrealistic and truly three-dimensional: real weight, chisel and casting marks, true grain, veins, polish and reflections of the material named. Finest temple workmanship, calm noble faces, correct hands and limbs. It stands in a small shrine niche of black marble with two gold columns unless the piece says otherwise. Hard soft-edged light from the upper left, deep shadow, black background. No people, no hands holding it, no writing, no letters, no hieroglyphs, no signs.

'''
G=[('Thoth','ibis-headed man standing, a reed pen in one hand and a scribe\'s palette in the other, a crescent with the full moon disc on his head','blue-green faience, lapis lazuli, silver'),('Isis','woman standing with long feathered wings opened from her arms, a throne-shaped crown on her head','gold, turquoise, lapis lazuli'),('Osiris','man wrapped as a mummy, tall white crown with two feathers, crook and flail crossed on his breast','green jade skin, white alabaster wrappings, gold'),('Horus','falcon-headed man striding, the tall double crown on his head, a long sceptre in his hand','gold, carnelian, lapis lazuli'),('Anubis','jackal-headed man standing, one hand on a small balance','polished black basalt, gold'),('Hathor','woman standing with cow\'s horns holding a red sun disc, a sistrum in her hand','red carnelian, gold, turquoise'),('Maat','woman kneeling with outspread winged arms, one tall ostrich feather upright on her head','white alabaster, gold, malachite'),('Ra','falcon-headed man seated on a throne, a great sun disc ringed by a cobra on his head','red granite, gold, sunstone'),('Sekhmet','lioness-headed woman seated on a throne, sun disc and cobra on her head, a papyrus staff upright in her hand','dark granodiorite, gold, red jasper')]
X='The book gives this for harm. Shown for knowledge.'
M=[(1,'the ruin of a person',X,'an iron ring standing upright, its wide face cut in deep relief','a dark figure in a hairy cloak with a belt, casting a small lance with the right hand'),(2,'reconciling with a ruler','','white wax and mastic','a crowned king'),(3,'good fortune','','a silver ring with a square face','a well-dressed woman seated in a chair, her right hand raised to her head'),(4,'separation and ill will',X,'red wax','a soldier on a horse holding a serpent in his right hand'),(5,'favour of those in office','','silver','the head of a man'),(6,'love between two','','white wax','two robed figures embracing'),(7,'every good thing','','silver','a well-dressed man holding up both hands to heaven in prayer'),(8,'victory','','tin','an eagle with the face of a man'),(9,'to cause illness',X,'lead','a robed man covering his eyes with his hands (the book has him maimed)'),(10,'easy childbirth and healing','','gold','the head of a lion'),(11,'respect and reverence','','gold plate','a man riding a lion, holding its ear in his left hand and holding out a gold bracelet in his right'),(12,'separating lovers',X,'black lead','a dragon fighting with a man'),(13,'harmony in marriage','','red wax for the man, white wax for the woman','a robed man and woman embracing'),(14,'divorce',X,'red copper','a dog biting its own tail'),(15,'friendship and good will','','not stated; our choice is pale marble','a man seated, writing letters'),(16,'gain in trade','','silver','a man seated on a chair holding a balance'),(17,'against thieves','','iron','an ape'),(18,'against fevers and belly pains','','copper','a snake holding its tail above its head'),(19,'easier birth','','copper','a woman holding her hands over her face'),(20,'hunting','','tin','an archer, half man and half horse'),(21,'the ruin of a person',X,'not stated; our choice is black jet, with a brass box beside it','a man with two faces, one before and one behind'),(22,'safety of those who flee','','iron','a man with wings on his feet and a helmet on his head'),(23,'laying waste',X,'iron','a cat with the head of a dog'),(24,'increase of herds','','ram\'s horn, the figure branded and carved into it','a robed woman holding her small son in her arms'),(25,'protecting trees and harvest','','fig wood','a man planting a young tree'),(26,'love and favour','','white wax and mastic','a robed woman washing and combing her long hair'),(27,'spoiling springs and wells',X,'red clay','a winged man holding an empty vessel full of holes'),(28,'gathering fish','','copper','a fish')]
o=H+'THE NINE GODS OF EGYPT\n'
for n,f,m in G: o+=f'\n{n}\nStatue of {n}: {f}. Made of {m}.\n'
o+='\n\nTHE 28 IMAGES OF THE MANSIONS OF THE MOON (Agrippa)\nThe materials are the book\'s unless marked. A pale round moon of alabaster is set in the back wall of each niche; that is our choice.\n'
for n,u,x,m,f in M: o+=f'\nMansion {n}: {u}\n'+(f'({x})\n' if x else '')+f'Small figure of {f}. Made of {m}. A pale alabaster moon behind it.\n'
o+='''

GUARDIANS AND PLANETS

Yohach and Kalach (Swart, Immediate Magic Part 1)
Two colossal heroic angel warriors side by side in one double shrine, clothed in all kinds of arms. On the viewer's left Yohach in gold and red carnelian; on the viewer's right Kalach in silver and lapis lazuli. The book gives them no metal: that is our choice.

Mercury, first image (Agrippa)
A handsome bearded young man with winged feet, in his left hand a rod with a serpent wound about it, in his right a dart. Made of golden agate and quicksilver-bright silver (our choice).

Mercury, second image (Agrippa)
A man riding on a peacock, with eagle's feet and a crest on his head, holding a cock of fire in his left hand. Made of blue and green enamelled gold with fire opal (our choice).

The Moon
Not written yet: her text must be read from the page first.
'''
o=o.replace('41 PIECES','40 PIECES').replace('''
The Moon
Not written yet: her text must be read from the page first.
''','')
open(sys.argv[1],'w').write(o); print(o.count('\nStatue of')+o.count('\nMansion ')+3)
