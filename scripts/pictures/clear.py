from mapping import *
CON={'noun.animal','noun.plant','noun.food','noun.body','noun.artifact','noun.object','noun.person'}
VERB=set('run swim eat sleep read write draw jump climb dance sing cook wash brush_teeth cry laugh drink dig push pull kick throw catch cut sew knit paint ride drive wave hug kiss yawn sneeze whisper shout pour spill bake fry grill peel iron_ skate ski walking running eating sitting dancing singing riding fishing swimming skiing camping bowling cycling boxing golf fencing surfing gymnastics archery karate judo yoga'.split())
FEEL=set('happy sad angry scared surprised tired sleepy dizzy sick hungry thirsty'.split())
BAD=set('set_ hard good light ending no exit new parking noun verb plural singular how what who why where when which soon love like danger music'.split())
def clear(k):
    s=SPEC[k]
    if k in MINUS: return False
    if k in PLUS: return True
    if re.search(r'[\^>]|m:"|\*',s) or s.startswith(('prep:','month:','ord:')): return False
    w=k.replace('_',' ')
    if k in BAD or k.startswith(('arrow',)): return False
    if k in VERB or k in FEEL: return True
    ss=senses(w,'n') or senses(base_word.get(k,w),'n')
    return bool(ss) and SYN[ss[0]][0] in CON and '+' not in s
MINUS=set('continent cosmos brave server silly human body miss round modern base officer bar senior equipment royal religious mobile raised weird spirit prison housing web muslim feed fake equal random innocent plain tape complicated programmer businessman alembic assembly cheat favourite daughter son grandfather grandmother partner world ground heel waterproof sneak straight down dj harvest lady worker cover grab office president ingredient internet lawyer emperor demon goblin cell sea skin technologist department_store stairway black_flag milky_way room come assistant caretaker microbe lotion medication outlet leo aries gemini capricorn aquarius scorpio taurus virgo sagittarius potentiometer card card_index clean gear judge guard thief can paw side blusher hoist fabric delicious slope snowboarding controller graduate capture'.split())
PLUS=set('battery birthday branch break carry city coin dictionary earrings glass headache headphones iron marbles medal microwave notebook playground radio sandals saw skeleton snow soda sunrise sunset swing t_rex thunder vacuum wood wrench whiteboard bicycle_helmet clownfish sand school_bag school lunchbox hairdryer eyebrows donkey alligator circus tyre rocket_ship sponge baseball trophy hoodie pajamas heels perfume brush fingers toes crutches bonfire lightning snowflake tornado teacup mug beaver bikini barcode cardboard carton chalk church crawl doughnut feet fig foggy funnel grapes heptagon hexagon octagon oval rectangle square trapezium hyacinth ice leaves leopard letter lettuce log money mixer otter pie_chart raccoon ring ruby saucer signpost sloth steam_train straw tin van wafer yarn zip sleeping soccer rugby ear_ache toothache stomachache crescent hopscotch skating rowing diving tickle video_game confetti hockey volcano'.split())
base_word={v:k for k,v in KEY.items()}
C=[k for k in SPEC if clear(k)]
if __name__=='__main__':
    print(len(C),len(SPEC)); print(' '.join(C)); print('\nKHÔNG RÕ (một hình):',' '.join(k for k in SPEC if k not in set(C) and not re.search(r'[\^>+]|"|\*',SPEC[k])))
