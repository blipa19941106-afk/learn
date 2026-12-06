# Remove or reword statements that were not confirmed by a search result.
import json, glob
E = {}
files = {}
for p in sorted(glob.glob('data/b*.json')):
    files[p] = json.load(open(p, encoding='utf-8'))
    for e in files[p]: E[e['id']] = e
def sub(i, k, old, new):
    v = E[i][k]
    if isinstance(v, list):
        hit = [n for n, x in enumerate(v) if old in x]; assert hit, (i, k, old)
        if new is None: del v[hit[0]]
        else: v[hit[0]] = v[hit[0]].replace(old, new)
    else:
        assert old in v, (i, k, old); E[i][k] = v.replace(old, new)
def setv(i, k, new): E[i][k] = new
def drop(i, k): assert k in E[i], (i, k); del E[i][k]

sub('e-cigarettes-cessation','f',' No clear evidence of serious harm appeared in trials lasting up to two years.',' The review found no evidence of increased serious harm from using them to quit; its authors say longer-term studies are still needed.')
sub('e-cigarettes-cessation','m','Ignoring that many successful quitters keep vaping.',None)
setv('ego-depletion','m',["Treating willpower as a tank that empties, and planning the day around it.","Reading the null result as proof that mental fatigue does not exist."])
sub('ego-depletion','e','against roughly d = 0.6 in the early literature','against the medium-sized effect reported by the early meta-analysis')
setv('alcohol-mortality','d',"The authors describe the idea that low-dose drinking protects against death as still controversial. Observational studies tend to show moderate drinkers outliving abstainers; this analysis attributes that to who ends up classified as an abstainer, and the authors add that Mendelian randomisation studies find no evidence of cardioprotection.")
sub('alcohol-mortality','gw',"Still observational, and other groups read the same literature as showing a small cardiovascular benefit.","Still observational, and the question remains controversial.")
drop('dementia-risk-factors','d')
sub('dementia-risk-factors','gw',"Few of the factors have trial evidence that modifying them prevents dementia.","The Commission itself describes the 45% as a theoretical reduction.")
setv('exercise-depression','d',"The authors rate confidence in their own estimates as low to very low and call for blinded trials to remove expectancy effects. How much of the effect would survive such trials is unknown.")
setv('antidepressants-efficacy','d',"Cipriani and colleagues read the trial data as clear evidence of efficacy for all 21 drugs. Stone and colleagues, analysing individual participants, conclude that a substantial drug-specific benefit is confined to about 15% of them. Both can hold: a modest mean produced by a subset with large effects.")
drop('milgram-obedience','d')
sub('milgram-obedience','f',"In Milgram's 1960s experiments a majority of participants continued to the highest shock level when instructed.","In one version of Milgram's original experiment, 26 of 40 participants continued to the highest shock level when instructed.")
setv('milgram-obedience','e',"Large: a clear majority complied, in the 1960s and in 2015.")
setv('milgram-obedience','n',"It does not show obedience to any order whatever, and the shortened modern procedure cannot test the original maximum shock.")
setv('milgram-obedience','u',"Expect yourself to comply with legitimate-seeming authority more readily than you would predict. Most people who hear about the experiment are sure they would refuse.")
setv('milgram-obedience','gw',"Replicated half a century later in another country, but modern versions must stop early for ethical reasons, so the full original procedure cannot be retested.")
setv('screens-wellbeing','d',"The authors show that the same data sets can yield negative, positive or null associations depending on analytic choices, which is why published studies conflict. Whether a small average association conceals larger harm from particular kinds of use is not settled by this study.")
drop('loss-aversion','d')
setv('loss-aversion','g','B')
sub('loss-aversion','gw',"But estimates vary widely between studies, and critics argue the effect depends on stakes and framing.","Individual estimates vary between studies, and the figure averages over very different tasks.")
setv('loss-aversion','n',"It does not show that everyone is loss averse in every situation. The figure is an average across many kinds of task and population.")
sub('choice-overload','f',"The idea became famous through a field study with a display of jams and was popularised as the paradox of choice.","The choice overload hypothesis says that more options can reduce the motivation to choose or satisfaction with the choice; it has been popularised as the tyranny of choice.")
sub('choice-overload','m',"Generalising from one striking field experiment.","Generalising from a few striking experiments.")
sub('power-posing','gw',"A well-powered replication, further failed replications, and a retraction of belief by the original first author.","A well-powered replication and a public change of position by the original first author.")
sub('brain-training','gw',", consistent with later meta-analyses of working-memory training","")
setv('replication-crisis','gw',"A large, coordinated effort using original materials and high-powered designs. One sample of 100 studies from three journals in one year.")
sub('replication-crisis','n'," Cognitive studies replicated more often than social ones.","")
setv('replication-crisis','e',"Effects shrank by about half on replication, on average, and about two in three did not reach conventional significance again in this sample.")
sub('p-hacking','f',"Simulations combined four common choices: picking among two outcome measures, adding participants after peeking at results, optionally controlling for a covariate, and dropping a condition. Together these raised","Simulations combined common choices, such as picking among outcome measures and deciding the sample size while looking at the results. Together these raised")
E['p-hacking']['q'][0][0]="How high did the false-positive rate climb when flexible practices were combined?"; E['p-hacking']['q'][1]=["Name two researcher degrees of freedom.","Choosing among outcome measures; deciding sample size while looking at the results. Others include adding covariates or dropping observations."]
setv('melatonin','n',"The review covers primary sleep disorders only. It does not address jet lag or shift work.")
setv('melatonin','u',"Expect little from melatonin for ordinary insomnia: the benefit is real but a matter of minutes.")
setv('heritability-traits','gw',"Essentially the entire published twin literature. The estimate inherits the assumptions of the twin design.")
setv('campaign-persuasion','e',"About zero on vote choice in general elections.")
sub('habit-formation','e'," Simple behaviours became automatic faster than exercise.","")
setv('nudges','gw',"A large literature with clear publication bias and effects that vary considerably across studies. A single average says little.")
setv('nudges','n',"It does not show that no nudge works. Even after correction, effects differ widely from one intervention to another.")
setv('nudges','u',"Judge a specific nudge by its own trials, ideally large field experiments, and not by the reputation of nudging.")
setv('smoking-mortality','n',"The cohort is male British doctors followed from 1951. Other populations lie outside this study.")
setv('semaglutide-step1','gw',"A large double-blind RCT with a very large effect. Funded by the manufacturer, and outcomes after stopping lie outside this trial.")
sub('time-restricted-eating','gw'," Other trials point the same way.","")
setv('low-fat-vs-low-carb','gw',"A large, year-long, well-run RCT with a planned test of the personalisation hypotheses.")
sub('cbt-insomnia','u'," A GP or sleep clinic can refer; validated digital programmes exist."," A GP or sleep clinic can refer.")
sub('stanford-prison-experiment','f',"The study was never a controlled experiment and was not published in the usual peer-reviewed way at the time.","The study had no control condition.")
sub('stanford-prison-experiment','m',"Guard behaviour was shaped by the experimenters, and many guards did not behave cruelly.","Guard behaviour was shaped by the experimenters.")
sub('facial-feedback','f',"A 1988 study reported","An influential earlier study reported")
sub('bystander-intervention','f',"Laboratory research since the 1960s concluded","Half a century of research concluded")
sub('backfire-effect','gw'," Later replications agree.","")
sub('spacing-effect','gw',"Most use verbal materials in the laboratory; classroom studies are fewer but agree.","Most use verbal recall tasks.")
sub('social-relationships-mortality','m',"\"Loneliness is as deadly as 15 cigarettes a day.\" A comparison of effect sizes across different study types, not a tested equivalence.","Reading \"comparable to smoking\" as a tested equivalence. It is a comparison of effect sizes across different kinds of study.")
sub('mediterranean-diet-predimed','e'," With 288 events among 7,447 people over the trial, the absolute difference is a few events per 1,000 people per year."," With 288 events among 7,447 participants in the whole trial, the absolute difference is small.")
for p, arr in files.items():
    json.dump(arr, open(p, 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
print('tightened', len(E), 'entries;', sum(1 for e in E.values() if 'd' in e), 'with a disagreement note')
