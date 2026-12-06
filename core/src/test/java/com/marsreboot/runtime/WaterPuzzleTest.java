package com.marsreboot.runtime;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/** Actual Python and Java simulation, no rendering. */
public final class WaterPuzzleTest {
    private static int checks;
    public static void main(String[] args) throws Exception {
        var runtime=new PythonRuntime(Path.of(System.getProperty("mars.pythonDir"),"python.exe"));
        var result=runtime.execute(PuzzleDefinition.FOUR,PuzzleDefinition.FOUR.reference(),100,new AtomicBoolean(),()->{});
        if(result.status()!=RunCoordinator.Status.SUCCESS || result.scenarios().size()!=2)throw new AssertionError(result);
        int actions=result.scenarios().stream().mapToInt(s->s.result().snapshot().actionCount()).sum();
        int water=result.scenarios().stream().mapToInt(s->s.result().snapshot().waterUsed()).sum();
        if(actions!=10 || water!=4)throw new AssertionError("Expected 5 actions/2 water per scenario");
        for(var scenario:result.scenarios()) {
            var state=scenario.result().snapshot();
            check(state.actionCount()==5 && state.waterUsed()==2 && state.waterRemaining()==0,"per-scenario fresh budget");
            check(state.apiCallCount()==9 && state.dryCells().isEmpty(),"sensor requests, dry targets");
        }
        String hardcode="water()\nmove('east')\nmove('east')\nwater()\nmove('east')";
        var hardcoded=runtime.execute(PuzzleDefinition.FOUR,hardcode,101,new AtomicBoolean(),()->{});
        check(hardcoded.status()==RunCoordinator.Status.INCOMPLETE && hardcoded.scenarios().size()==2,"hardcode fails second scenario");
        check(hardcoded.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS,"hardcode passes first scenario only");
        check(hardcoded.message().contains("p4-b"),"failure identifies scenario B");
        var naive=runtime.execute(PuzzleDefinition.FOUR,"for x in range(4):\n    water()\n    if x < 3: move('east')",102,new AtomicBoolean(),()->{});
        check(naive.status()==RunCoordinator.Status.INCOMPLETE && naive.scenarios().size()==1,"wasteful solution fail-fast");
        var partial=runtime.execute(PuzzleDefinition.FOUR,"water()",103,new AtomicBoolean(),()->{});
        check(partial.status()==RunCoordinator.Status.INCOMPLETE && partial.scenarios().size()==1,"partial target fails");
        var error=runtime.execute(PuzzleDefinition.FOUR,PuzzleDefinition.FOUR.reference()+"\n1/0",104,new AtomicBoolean(),()->{});
        check(error.status()==RunCoordinator.Status.ERROR && error.scenarios().size()==1,"error after targets cannot pass");
        String fresh="try:\n    seen += 1\nexcept NameError:\n    seen = 1\nassert seen == 1\n"+PuzzleDefinition.FOUR.reference();
        check(runtime.execute(PuzzleDefinition.FOUR,fresh,105,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.SUCCESS,"namespace fresh per process");
        var waterOnP1=runtime.execute(PuzzleDefinition.ONE,"water()",106,new AtomicBoolean(),()->{});
        check(waterOnP1.status()==RunCoordinator.Status.ERROR,"water API unavailable on P1");
        check(!waterOnP1.message().contains("pada P4"),"water error message is not hardcoded to P4 only: "+waterOnP1.message());
        var cancelled=new AtomicBoolean();var ready=new java.util.concurrent.atomic.AtomicInteger();
        var stopped=runtime.execute(PuzzleDefinition.FOUR,PuzzleDefinition.FOUR.reference(),107,cancelled,()->{if(ready.incrementAndGet()==2)cancelled.set(true);});
        check(stopped.status()==RunCoordinator.Status.STOPPED && stopped.scenarios().size()==2,"Stop during second process");
        var bounded=new PythonRuntime(Path.of(System.getProperty("mars.pythonDir"),"python.exe"),15000,1000);
        var timeout=bounded.execute(PuzzleDefinition.FOUR,"if not needs_water():\n    while True: pass\n"+PuzzleDefinition.FOUR.reference(),108,new AtomicBoolean(),()->{});
        check(timeout.status()==RunCoordinator.Status.TIMEOUT && timeout.scenarios().size()==2,"timeout second scenario after first passed");
        var flood=runtime.execute(PuzzleDefinition.FOUR,"for i in range(100): print('é' * 100)\n"+PuzzleDefinition.FOUR.reference(),109,new AtomicBoolean(),()->{});
        check(flood.status()==RunCoordinator.Status.SUCCESS && flood.output().getBytes(java.nio.charset.StandardCharsets.UTF_8).length<8300,"combined output remains bounded across scenarios");
        check(flood.scenarios().stream().allMatch(s->s.result().output().isEmpty()),"subresults do not retain duplicate output logs");
        var a=new RuntimeProtocol(5,"p4-a");var b=new RuntimeProtocol(5,"p4-b");
        try{b.decode(a.encode("ready",RuntimeProtocol.object()));throw new AssertionError("cross-scenario frame accepted");}catch(IllegalArgumentException expected){checks++;}
        try(var coordinator=new RunCoordinator(runtime)) {
            check(!coordinator.selectPuzzle(PuzzleDefinition.FOUR),"P4 initially locked");
            for(var p:java.util.List.of(PuzzleDefinition.ONE,PuzzleDefinition.TWO,PuzzleDefinition.THREE)) {
                check(coordinator.selectPuzzle(p),"prior puzzle selection");
                coordinator.run(p.reference());finish(coordinator);
                check(coordinator.view().completed(),"prior puzzle complete");
            }
            check(coordinator.selectPuzzle(PuzzleDefinition.FOUR),"P3 unlocks P4");
            coordinator.run(PuzzleDefinition.FOUR.reference());
            await(()->{coordinator.update(.35f,true);return coordinator.view().scenariosPassed()==1;});
            check(coordinator.view().scenarioNumber()==1 && coordinator.view().snapshot().robot().x()==3
                && coordinator.view().snapshot().dryCells().isEmpty(),"final frame of scenario A is presented before reset to B");
            check(coordinator.view().activeLine()==2,"scenario A ends on its last sensor line");
            await(()->{coordinator.update(.35f,true);return coordinator.view().scenarioNumber()==2;});
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"first pass cannot grant progress");
            check(coordinator.view().activeLine()==0,"scenario B starts without an old line");
            check(coordinator.view().snapshot().waterRemaining()==2 && coordinator.view().totalActions()==5,"second replay starts from fresh water");
            coordinator.stop();check(!coordinator.view().completed() && coordinator.view().status()==RunCoordinator.Status.STOPPED,"Stop between replays blocks completion");
            coordinator.reset();check(coordinator.view().scenarioNumber()==1 && coordinator.view().scenariosPassed()==0,"reset all scenario progress");
            coordinator.run(hardcode);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"second failure grants no progress");
            coordinator.run(PuzzleDefinition.FOUR.reference());finish(coordinator);
            check(coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"all replays required for completion");
            check(coordinator.view().totalActions()==10 && coordinator.view().totalWaterUsed()==4,"aggregate metrics");
            check(coordinator.selectPuzzle(PuzzleDefinition.FIVE),"P4 unlocks P5");
            check(coordinator.view().scenarioCount()==3,"P5 has three scenarios");
            String hardcodeP5="water()\nmove('east')\nmove('east')\nmove('east')\nwater()";
            var p5Hardcoded=runtime.execute(PuzzleDefinition.FIVE,hardcodeP5,110,new AtomicBoolean(),()->{});
            check(p5Hardcoded.status()==RunCoordinator.Status.INCOMPLETE && p5Hardcoded.scenarios().size()==2,"P5 hardcode fails second scenario");
            check(p5Hardcoded.message().contains("p5-b"),"P5 failure identifies scenario B");
            coordinator.run(hardcodeP5);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"P5 hardcode grants no progress");
            String hardcodeP5C="if needs_water():\n    water()\n    move('east')\n    move('east')\n    move('east')\n    water()\nelse:\n    move('east')\n    water()\n    move('east')\n    water()";
            var p5CFail=runtime.execute(PuzzleDefinition.FIVE,hardcodeP5C,111,new AtomicBoolean(),()->{});
            check(p5CFail.status()==RunCoordinator.Status.INCOMPLETE && p5CFail.scenarios().size()==3,"P5 partial-branch fails third scenario");
            check(p5CFail.message().contains("p5-c"),"P5 failure identifies scenario C: "+p5CFail.message());
            coordinator.run(hardcodeP5C);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"P5 failure on p5-c grants no progress");
            coordinator.run(PuzzleDefinition.FIVE.reference());finish(coordinator);
            check(coordinator.view().completed() && coordinator.view().scenariosPassed()==3,"P5 completes after all three scenario replays");
            check(coordinator.view().totalActions()==15 && coordinator.view().totalWaterUsed()==6,"P5 aggregate 15 actions / 6 water");

            // --- P6-P9 (RULES.md section 17): planting, valves, maze, main pump ---
            check(!coordinator.selectPuzzle(PuzzleDefinition.B1),"B1 stays locked until P6");
            check(!coordinator.selectPuzzle(PuzzleDefinition.SEVEN),"P7 locked before P6");
            checkMain(runtime,coordinator,PuzzleDefinition.SIX,23,34,78,"def rawat_bed(arah):\n    for i in range(6):\n        move(arah)\n        if get_pos() in [(3, 0), (5, 2), (1, 2), (4, 4)]:\n            plant()\n\nrawat_bed(\"east\")\nmove(\"north\")\nmove(\"north\")\nrawat_bed(\"west\")\nmove(\"north\")\nmove(\"north\")\nrawat_bed(\"east\")",130);
            var notSpot=runtime.execute(PuzzleDefinition.SIX,"print(plant())",131,new AtomicBoolean(),()->{});
            check(notSpot.status()==RunCoordinator.Status.INCOMPLETE && notSpot.output().contains("False")
                && notSpot.scenarios().get(0).result().snapshot().actionCount()==1,"plant() off a plant spot returns False and costs 1 action");
            var twice=runtime.execute(PuzzleDefinition.SIX,"move('east')\nmove('east')\nmove('east')\nprint(can_plant(), plant(), can_plant(), plant())",132,new AtomicBoolean(),()->{});
            check(twice.output().contains("True True False False"),"a plant spot takes one seed, then can_plant() is False: "+twice.output());
            check(runtime.execute(PuzzleDefinition.FIVE,"plant()",133,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.ERROR,"plant() unavailable outside P6");

            checkMain(runtime,coordinator,PuzzleDefinition.SEVEN,35,26,58,"def pergi_ke(tujuan):\n    tx, ty = tujuan\n    x, y = get_pos()\n    while x < tx:\n        move(\"east\")\n        x += 1\n    while x > tx:\n        move(\"west\")\n        x -= 1\n    while y < ty:\n        move(\"north\")\n        y += 1\n    while y > ty:\n        move(\"south\")\n        y -= 1\n\nfor titik in [(2, 3), (5, 4), (6, 1)]:\n    pergi_ke(titik)\n    activate()",134);
            var listed=runtime.execute(PuzzleDefinition.SEVEN,"print(get_targets())",135,new AtomicBoolean(),()->{});
            check(listed.output().contains("[(2, 3), (5, 4), (6, 1)]"),"get_targets() returns tuples in fixture order: "+listed.output());
            var wrongCell=runtime.execute(PuzzleDefinition.SEVEN,"print(activate())\nprint(len(get_targets()))",136,new AtomicBoolean(),()->{});
            check(wrongCell.output().contains("False") && wrongCell.output().contains("3"),"activate() off a target returns False and changes nothing");
            check(runtime.execute(PuzzleDefinition.SEVEN,"is_blocked(1, 1)",137,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.ERROR,"is_blocked() only on P9");

            String p8Exit=PuzzleDefinition.EIGHT.reference().replace("if get_pos() in get_targets():","if get_pos() == (6, 4):");
            checkMain(runtime,coordinator,PuzzleDefinition.EIGHT,24,90,92,p8Exit,138);
            var buggy=runtime.execute(PuzzleDefinition.EIGHT,PuzzleDefinition.EIGHT.starter(),139,new AtomicBoolean(),()->{});
            check(buggy.status()==RunCoordinator.Status.LIMIT_EXCEEDED,"P8 starter without a visited set bounces until the action limit: "+buggy.message());
            String otherOrder=PuzzleDefinition.EIGHT.reference().replace("[\"north\", \"east\", \"south\", \"west\"]","[\"west\", \"south\", \"east\", \"north\"]");
            check(!otherOrder.equals(PuzzleDefinition.EIGHT.reference()),"direction order was replaced");
            check(runtime.execute(PuzzleDefinition.EIGHT,otherOrder,140,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.SUCCESS,"any correct DFS direction order fits the P8 limit");

            String p9Fixed=PuzzleDefinition.NINE.reference().replace("get_targets()[0]","(0, 4)");
            checkMain(runtime,coordinator,PuzzleDefinition.NINE,29,11,32,p9Fixed,141);
            String stackPlan=PuzzleDefinition.NINE.reference().replace("x, y = antrean[i]\n        i += 1","x, y = antrean.pop()");
            check(!stackPlan.equals(PuzzleDefinition.NINE.reference()),"queue was replaced by a stack");
            check(runtime.execute(PuzzleDefinition.NINE,stackPlan,145,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.LIMIT_EXCEEDED,
                "planning with a stack (DFS) finds a longer route and runs out of actions on P9");
            var dfsOnP9=runtime.execute(PuzzleDefinition.NINE,PuzzleDefinition.EIGHT.reference(),142,new AtomicBoolean(),()->{});
            check(dfsOnP9.status()==RunCoordinator.Status.LIMIT_EXCEEDED,"exploring without a plan runs out of actions on P9: "+dfsOnP9.message());
            var walls=runtime.execute(PuzzleDefinition.NINE,"print(is_blocked(-1, 0), is_blocked(4, 0), is_blocked(1, 0), is_blocked(1 << 32, 0), is_blocked(10 ** 20, 0))",143,new AtomicBoolean(),()->{});
            check(walls.output().contains("True True False True True"),"is_blocked() reports outside, wall, open and huge coordinates: "+walls.output());
            check(runtime.execute(PuzzleDefinition.SIX,"activate()",146,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.ERROR,"activate() unavailable on P6");
            check(runtime.execute(PuzzleDefinition.SEVEN,"harvest()",147,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.ERROR,"harvest() unavailable on P7");
            check(runtime.execute(PuzzleDefinition.SIX,"can_harvest()",148,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.ERROR,"can_harvest() unavailable on P6");
            check(runtime.execute(PuzzleDefinition.NINE,"is_blocked('a', 0)",144,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.ERROR,"is_blocked() rejects non-integers");
            for(PuzzleDefinition puzzle:PuzzleDefinition.values()) {
                if(!puzzle.isBonus()) check(coordinator.isCompleted(puzzle),"main puzzle "+puzzle.code()+" completed");
            }

            // --- B1 Akar Kebun (7x5 root map) ---
            check(PuzzleDefinition.B1.code().equals("B1"),"B1 code is B1, never P6");
            check(PuzzleDefinition.B1.columns()==7 && PuzzleDefinition.B1.rows()==5,"B1 is 7x5");
            check(coordinator.selectPuzzle(PuzzleDefinition.B1),"P6 unlocks B1");
            check(coordinator.view().scenarioCount()==2 && coordinator.view().scenarioId().equals("b1-a"),"B1 has two scenarios starting with b1-a");
            check(coordinator.view().snapshot().robot().x()==3 && coordinator.view().snapshot().robot().y()==4,"B1 starts at (3,4)");
            check(PuzzleDefinition.B1.fixture().blocked().size()==21,"B1 has 21 blocked tiles and 14 passable root tiles");

            // Wall bump returns False, stays at (3,4), and costs 1 action each.
            String wallCheck="assert not move('west')\nassert not move('east')\nassert not move('north')\nassert get_pos() == (3, 4)";
            var wallRes=runtime.execute(PuzzleDefinition.B1,wallCheck,112,new AtomicBoolean(),()->{});
            check(wallRes.status()==RunCoordinator.Status.INCOMPLETE && wallRes.scenarios().size()==1,"wall test ends incomplete without error");
            check(wallRes.scenarios().get(0).result().snapshot().actionCount()==3,"each blocked move costs 1 action");

            // Action limit (>36 actions) triggers LIMIT_EXCEEDED.
            String overAction="for i in range(40):\n    move('west')";
            var overActionRes=runtime.execute(PuzzleDefinition.B1,overAction,113,new AtomicBoolean(),()->{});
            check(overActionRes.status()==RunCoordinator.Status.LIMIT_EXCEEDED && overActionRes.scenarios().get(0).result().snapshot().actionCount()==36,"B1 enforces 36 action limit");

            // API call limit with 0 actions triggers LIMIT_EXCEEDED.
            String overApi="for i in range(1100):\n    needs_water()";
            var overApiRes=runtime.execute(PuzzleDefinition.B1,overApi,114,new AtomicBoolean(),()->{});
            check(overApiRes.status()==RunCoordinator.Status.LIMIT_EXCEEDED && overApiRes.scenarios().get(0).result().snapshot().actionCount()==0,"B1 enforces API call limit at 0 actions");

            // Hardcoded b1-a solution passes b1-a, fails b1-b, grants no progress.
            String b1Hardcode="move('south')\nfor i in range(3): move('west')\nwater()\nfor i in range(3): move('east')\nfor i in range(3): move('south')\nwater()";
            var b1HardRes=runtime.execute(PuzzleDefinition.B1,b1Hardcode,115,new AtomicBoolean(),()->{});
            check(b1HardRes.status()==RunCoordinator.Status.INCOMPLETE && b1HardRes.scenarios().size()==2,"B1 hardcode fails b1-b");
            check(b1HardRes.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS && b1HardRes.message().contains("b1-b"),"B1 hardcode passes b1-a then fails b1-b");
            coordinator.run(b1Hardcode);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"B1 hardcode grants no progress");

            // Watering all 4 tips fails both scenarios (runs out of 2 water).
            String b1WaterAll="def tip(a, b, n):\n    for i in range(n): move(a)\n    water()\n    for i in range(n): move(b)\nmove('south')\ntip('west','east',3)\ntip('east','west',3)\nmove('south')\nmove('south')\ntip('east','west',3)\ntip('south','north',1)";
            var b1AllRes=runtime.execute(PuzzleDefinition.B1,b1WaterAll,116,new AtomicBoolean(),()->{});
            check(b1AllRes.status()==RunCoordinator.Status.INCOMPLETE && b1AllRes.scenarios().size()==1,"B1 watering all tips fails b1-a");

            // while move(...) version passes with 29 actions/scenario (58 total).
            String b1While="def cabang(a, b):\n    n = 0\n    while move(a):\n        n += 1\n    if needs_water():\n        water()\n    for i in range(n):\n        move(b)\nmove('south')\ncabang('west','east')\ncabang('east','west')\nmove('south')\nmove('south')\ncabang('east','west')\ncabang('south','north')";
            var b1WhileRes=runtime.execute(PuzzleDefinition.B1,b1While,117,new AtomicBoolean(),()->{});
            check(b1WhileRes.status()==RunCoordinator.Status.SUCCESS && b1WhileRes.scenarios().size()==2,"B1 while-move passes both scenarios");
            int whileActions=b1WhileRes.scenarios().stream().mapToInt(s->s.result().snapshot().actionCount()).sum();
            check(whileActions==58,"B1 while-move takes 29 actions/scenario (58 total), got "+whileActions);

            // Reference solution passes with 25 actions/scenario (50 total), 4 water total.
            coordinator.run(PuzzleDefinition.B1.reference());finish(coordinator);
            check(coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"B1 reference completes both scenarios");
            check(coordinator.view().totalActions()==50 && coordinator.view().totalWaterUsed()==4,"B1 aggregate 50 actions / 4 water");

            // --- B2-B4 bonus puzzles (RULES.md section 16) ---
            check(!coordinator.selectPuzzle(PuzzleDefinition.B3) && !coordinator.selectPuzzle(PuzzleDefinition.B4),"B3/B4 stay locked after B1");
            checkBonus(runtime,coordinator,PuzzleDefinition.B2,0,0,22,34,72,
                "kering = [(2, 0), (0, 3), (6, 1)]\n"
                + "rute = [('east', 3), ('north', 2), ('west', 3), ('north', 2), ('east', 6), ('south', 4), ('west', 1)]\n"
                + "for arah, langkah in rute:\n    for i in range(langkah):\n        move(arah)\n        if get_pos() in kering:\n            water()",120);
            // Accepted gap (RULES.md section 16): seven while-loops instead of a list stay within 34 actions.
            String b2While="for arah in ['east', 'north', 'west', 'north', 'east', 'south', 'west']:\n    while move(arah):\n        if needs_water():\n            water()";
            var b2WhileRes=runtime.execute(PuzzleDefinition.B2,b2While,121,new AtomicBoolean(),()->{});
            check(b2WhileRes.status()==RunCoordinator.Status.SUCCESS && b2WhileRes.scenarios().size()==3
                && b2WhileRes.scenarios().stream().allMatch(s->s.result().snapshot().actionCount()==31),"B2 while-only route passes with 31 actions (accepted): "+b2WhileRes.message());
            check(!coordinator.selectPuzzle(PuzzleDefinition.B4),"B4 stays locked after B2");

            checkBonus(runtime,coordinator,PuzzleDefinition.B3,0,0,17,52,111,
                "kering = [(0, 3), (2, 2), (6, 1)]\n"
                + "for cabang in range(4):\n    while move('north'):\n        if get_pos() in kering:\n            water()\n    while move('south'):\n        pass\n"
                + "    if cabang < 3:\n        move('east')\n        move('east')",122);
            // Accepted gap: branch lengths are the same in every scenario, so a hardcoded for-loop is cheaper.
            String b3Lengths="def periksa():\n    if needs_water():\n        water()\n"
                + "panjang = [4, 2, 3, 1]\nfor i in range(4):\n    for j in range(panjang[i]):\n        move('north')\n        periksa()\n"
                + "    for j in range(panjang[i]):\n        move('south')\n    if i < 3:\n        move('east')\n        periksa()\n        move('east')\n        periksa()";
            var b3LengthsRes=runtime.execute(PuzzleDefinition.B3,b3Lengths,123,new AtomicBoolean(),()->{});
            check(b3LengthsRes.status()==RunCoordinator.Status.SUCCESS
                && b3LengthsRes.scenarios().stream().allMatch(s->s.result().snapshot().actionCount()==29),"B3 hardcoded lengths pass with 29 actions (accepted gap)");

            checkBonus(runtime,coordinator,PuzzleDefinition.B4,0,2,16,48,102,
                "kering = [(1, 4), (3, 0), (5, 1)]\n"
                + "def ke_ujung(arah):\n    n = 0\n    while move(arah):\n        n += 1\n        if get_pos() in kering:\n            water()\n    return n\n"
                + "for i in range(3):\n    move('east')\n    for j in range(ke_ujung('north')):\n        move('south')\n    for j in range(ke_ujung('south')):\n        move('north')\n    if i < 2:\n        move('east')",124);
            // Returning with while alone overshoots into the opposite branch and never reaches the next column.
            String b4WhileOnly="for i in range(3):\n    move('east')\n    while move('north'):\n        if needs_water():\n            water()\n"
                + "    while move('south'):\n        if needs_water():\n            water()\n    move('east')";
            var b4WhileRes=runtime.execute(PuzzleDefinition.B4,b4WhileOnly,125,new AtomicBoolean(),()->{});
            var b4Stuck=b4WhileRes.scenarios().isEmpty()?null:b4WhileRes.scenarios().get(0).result().snapshot();
            check(b4WhileRes.status()==RunCoordinator.Status.INCOMPLETE && b4WhileRes.scenarios().size()==1 && b4Stuck!=null
                && b4Stuck.robot().x()==1 && b4Stuck.robot().y()==1 && b4Stuck.waterUsed()==1 && b4Stuck.actionCount()<=48,
                "B4 while-only return overshoots south and stays in column 1: "+b4WhileRes.message()+" "+b4Stuck);
        }
        try(var lockedBonus=new RunCoordinator(runtime)) {
            check(!lockedBonus.selectPuzzle(PuzzleDefinition.B2) && !lockedBonus.selectPuzzle(PuzzleDefinition.B3)
                && !lockedBonus.selectPuzzle(PuzzleDefinition.B4),"B2-B4 locked at start");
        }
        try(var lockedCheck=new RunCoordinator(runtime)) {
            check(!lockedCheck.selectPuzzle(PuzzleDefinition.B1),"B1 locked before P5");
        }
        System.out.println("PASS: "+checks+" P4-P9 & B1-B4 multi-scenario/runtime/progression assertions.");
    }


    /** Shared checks for P6-P9: unlock order, 7x5 map, limits, a scenario-a-only program fails b, reference totals. */
    private static void checkMain(PythonRuntime runtime,RunCoordinator coordinator,PuzzleDefinition puzzle,int passable,
            int actionLimit,int referenceActions,String rememberA,long id)throws Exception {
        String code=puzzle.code().toLowerCase(java.util.Locale.ROOT);
        check(!puzzle.isBonus() && puzzle.columns()==7 && puzzle.rows()==5,puzzle+" is a 7x5 main puzzle");
        check(coordinator.selectPuzzle(puzzle),puzzle.prerequisite()+" unlocks "+puzzle);
        check(coordinator.view().scenarioCount()==3 && coordinator.view().scenarioId().equals(code+"-a"),puzzle+" has three scenarios");
        check(coordinator.view().snapshot().robot().x()==0 && coordinator.view().snapshot().robot().y()==0,puzzle+" starts at (0,0)");
        check(35-puzzle.fixture().blocked().size()==passable,puzzle+" passable tiles");
        check(puzzle.actionLimit()==actionLimit,puzzle+" action limit");
        var remembered=runtime.execute(puzzle,rememberA,id,new AtomicBoolean(),()->{});
        check(remembered.status()!=RunCoordinator.Status.SUCCESS && remembered.scenarios().size()==2
            && remembered.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS
            && remembered.message().contains(code+"-b"),puzzle+" scenario-a-only program passes a then fails b: "+remembered.message());
        coordinator.run(puzzle.reference());finish(coordinator);
        check(coordinator.view().completed() && coordinator.view().scenariosPassed()==3,puzzle+" reference completes all scenarios: "+coordinator.view().status()+" "+coordinator.view().message());
        check(coordinator.view().totalActions()==referenceActions,puzzle+" reference totals "+coordinator.view().totalActions()+" actions");
        check(puzzle.referenceActions()==referenceActions,puzzle+" referenceActions matches the reference run");
    }
    /**
     * Shared checks for a bonus puzzle: unlocked by the previous one, 7x5 map with the expected
     * start, passable tiles and action limit; a program that remembers scenario a's dry tiles
     * fails scenario b; the reference completes all three scenarios with the expected totals.
     */
    private static void checkBonus(PythonRuntime runtime,RunCoordinator coordinator,PuzzleDefinition puzzle,int startX,int startY,
            int passable,int actionLimit,int referenceActions,String rememberA,long id)throws Exception {
        String code=puzzle.code().toLowerCase(java.util.Locale.ROOT);
        check(puzzle.isBonus() && puzzle.columns()==7 && puzzle.rows()==5,puzzle+" is a 7x5 bonus puzzle");
        check(coordinator.selectPuzzle(puzzle),puzzle.prerequisite()+" unlocks "+puzzle);
        check(coordinator.view().scenarioCount()==3 && coordinator.view().scenarioId().equals(code+"-a"),puzzle+" has three scenarios");
        check(coordinator.view().snapshot().robot().x()==startX && coordinator.view().snapshot().robot().y()==startY,puzzle+" start");
        check(35-puzzle.fixture().blocked().size()==passable,puzzle+" passable tiles");
        check(puzzle.actionLimit()==actionLimit && puzzle.fixture().waterSupply()==3,puzzle+" limits");
        var remembered=runtime.execute(puzzle,rememberA,id,new AtomicBoolean(),()->{});
        check(remembered.status()==RunCoordinator.Status.INCOMPLETE && remembered.scenarios().size()==2
            && remembered.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS
            && remembered.message().contains(code+"-b"),puzzle+" remembered positions pass a then fail b: "+remembered.message());
        coordinator.run(puzzle.reference());finish(coordinator);
        check(coordinator.view().completed() && coordinator.view().scenariosPassed()==3,puzzle+" reference completes all scenarios: "+coordinator.view().status());
        check(coordinator.view().totalActions()==referenceActions && coordinator.view().totalWaterUsed()==9,
            puzzle+" reference totals "+coordinator.view().totalActions()+" actions / "+coordinator.view().totalWaterUsed()+" water");
        check(puzzle.referenceActions()==referenceActions,puzzle+" referenceActions matches the reference run");
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
    private static void finish(RunCoordinator coordinator)throws Exception {await(()->{coordinator.update(.35f,true);return coordinator.view().canRun();});}
    private static void await(java.util.function.BooleanSupplier predicate)throws Exception {
        long end=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(8);
        while(!predicate.getAsBoolean()){if(System.nanoTime()>end)throw new AssertionError("wait timed out");Thread.sleep(5);}
    }
}
