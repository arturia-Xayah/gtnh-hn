// Standard width is 400 GUI units. Text in the diagrams is larger than vanilla CJK text.
window.render = (name,h,book) => {
  const canvas=document.createElement('canvas'), c=canvas.getContext('2d');
  canvas.width=name==='chapter'?1760:800;
  canvas.height=h;
  const ink='#13293f', blue='#075481', green='#00624e', red='#943323', gold='#863f0b', violet='#533c8b';
  const colors=[blue,green,violet,gold], white='#fff', line='#b0c3cb';
  const fills=['#deeffb','#def5eb','#eee8ff','#ffefd8'];
  const box=(x,y,w,h,color,r=0,stroke=null,lw=2)=>{
    c.beginPath(); c.roundRect(x,y,w,h,r); c.fillStyle=color; c.fill();
    if(stroke){c.lineWidth=lw;c.strokeStyle=stroke;c.stroke();}
  };
  function text(t,x,y,size=26,color=ink,align='center',weight=650,max=795){
    c.fillStyle=color;c.font=weight+' '+size+'px "PingFang SC","Microsoft YaHei",sans-serif';
    c.textAlign=align;c.textBaseline='middle';
    const w=c.measureText(t).width;
    const left=x-(align==='center'?Math.min(w,max)/2:align==='right'?Math.min(w,max):0);
    if(w>max*1.12 || left<0 || left+Math.min(w,max)>canvas.width) console.log(name+' check '+t+' '+w+' max '+max);
    c.fillText(t,x,y,max);
  }
  function edge(x,y,X,Y,col=ink,width=5,tip=false){
    c.save(); c.translate(x,y);c.rotate(Math.atan2(Y-y,X-x)); const end=Math.hypot(X-x,Y-y);
    c.fillStyle=col;c.fillRect(0,-width/2,end-(tip?11:0),width);
    if(tip){ c.beginPath();c.moveTo(end,0);c.lineTo(end-16,-11);c.lineTo(end-16,11);c.fill(); }
    c.restore();
  }
  const arrow=(x,y,X,Y,col=blue)=>edge(x,y,X,Y,col,6,true);
  function icon(key,x,y,s=54){
    c.save(); c.translate(x-s/2,y-s/2);c.scale(s/16,s/16);c.imageSmoothingEnabled=false;
    const r=(x,y,w,h,color)=>box(x,y,w,h,color);
    function panel(color='#b3c0ce'){
      r(0,0,16,16,'#4b586e');r(1,1,14,14,'#f6fbff');r(2,2,13,13,color);
      r(3,3,10,10,'#586883');r(4,4,8,8,'#152e42');
    }
    if(art[key]){
      if(key==='controller'||key==='link')panel();
      const img=art[key];c.drawImage(img,0,0,img.width,Math.min(img.width,img.height),0,0,16,16);
    }else if(key==='air'){text('空',8,8,10,'#49505e');}
    else if(['Fe','Cu','Sn','foil'].includes(key)){
      const tint={Fe:'#c3d4e1',Cu:'#f68f51',Sn:'#89c2dd',foil:'#d1c3ea'}[key];
      for(let i=0;i<4;i++){r(4-i,4+i,11,6,'#253c50');r(5-i,5+i,9,4,tint);}
      r(5,5,9,1,'#fff');r(2,9,9,3,tint);r(2,8,9,1,'#fff');r(5,9,4,2,'#ffffff80');
    }else if(key==='water'){
      for(let i=0;i<12;i++){let w=[2,2,4,4,6,8,10,12,12,12,10,8][i];r(8-w/2,2+i,w,1,i>9?'#254fbd':'#278ef5');}
      r(4,9,1,2,'#ddffff');r(5,8,1,1,'#ddffff');
    }else if(['paper','tag','card','batch','qty','kind','block','stick'].includes(key)){
      const col={batch:blue,qty:violet,kind:green,block:gold,stick:blue}[key]||'#546676';
      r(2,1,12,14,'#273649');r(3,2,10,12,'#fffce9');r(4,3,8,3,col);
      if(['paper','tag'].includes(key)){r(4,8,8,1,col);r(4,10,6,1,col);r(4,12,4,1,col);}
      else{r(4,7,8,5,col);for(let i=4;i<=10;i+=3) r(i,12,2,2,'#d48b14');}
    }else if(key==='shell'||key==='hull'){
      const q=key==='shell';r(0,0,16,16,q?'#617193':'#5c6082');r(1,1,14,14,q?'#ebedf6':'#bbb8e3');
      r(2,2,12,12,q?'#adbccc':'#8385a9');r(3,3,10,10,q?'#e4e8f3':'#a7acdb');
      if(q){for(let x of [4,11])r(x,3,1,10,'#fcfdff');}
      else{r(4,4,8,8,'#d5d8e4');for(let x of [2,13])for(let y of [2,13])r(x,y,1,1,'#464367');}
    }else if(key==='cell'||key==='fluid'){
      for(let i=0;i<3;i++){r(1+i,5-i,14-i*2,6+2*i,'#2b384b');r(2+i,6-i,12-i*2,4+2*i,'#d4dfe8');}
      r(6,4,4,8,key==='fluid'?'#cf4087':'#6665bf');r(4,6,8,4,key==='fluid'?'#ff7ca9':'#9a99e7');r(5,6,3,2,'white');
    }else if(key==='coil'){
      r(0,0,16,16,'#563112');
      for(let y of [1,5,9,13]){r(1,y,14,2,'#ee7f22');r(2,y,9,1,'#ffdc75');r(11,y,2,2,'#b84909');}
    }else if(key==='drive'){
      panel();for(let x of [3,9])for(let y=3;y<=11;y+=2){r(x,y,4,2,'#192838');r(x,y,3,1,'#adb9c5');r(x+3,y,1,1,'#68df87');}
    }else if(key==='chest'){
      r(0,2,16,13,'#412c1f');r(1,3,14,11,'#b76019');r(1,3,14,3,'#f6ad3d');r(1,6,14,1,'#2e201f');r(7,6,2,4,'#e6f4ff');
    }else if(key==='cable'){r(0,5,16,6,'#344367');r(0,6,16,3,'#6b97d7');r(5,3,6,10,'#344367');r(6,4,4,8,'#77d9ed');}
    else if(key==='storage'||key==='p2p'||key==='sender'||key==='iface'){
      panel();let col={storage:'#3cc4b0',p2p:'#e49746',sender:'#54cbff',iface:'#bb9aff'}[key];
      for(let y of [4,7,10]){r(3,y,10,2,col);r(5,y,5,1,'#f6ffff');}
    }else if(key==='bus'||key==='outbus'||key==='port'){
      panel();r(5,5,6,6,'#343d46');
      const col=key==='bus'?'#39d8bf':key==='outbus'?'#ffc358':'#91a1ff';
      for(let i=0;i<4;i++){r(6,1,4,2,col);r(7,3,2,1,col);c.translate(16,0);c.rotate(Math.PI/2);}
    }else if(key==='signal'||key==='off'){r(7,5,2,10,'#754320');r(5,2,6,6,key==='off'?'#511e27':'#f14930');r(6,3,4,4,key==='off'?'#83484d':'#ffe882');}
    else if(['machine','filler','power','meter','red','green','grey','circuit','dot','glass','screen'].includes(key)){
      const col={red:'#fe7773',green:'#60db9f',grey:'#b3c0ce',filler:'#ffbe47',circuit:'#3ed583'}[key];
      panel(col);r(5,5,6,6,col||'#469fc5');
      if(key==='power'){r(7,3,3,5,'#ffea65');r(5,7,6,2,'#ffea65');r(6,8,2,5,'#ffea65');}
      else if(key==='meter'||key==='screen'){r(4,7,8,1,'#fff');r(5,9,4,1,'#fff');}
    }else throw Error('Unknown symbol '+key);
    c.restore();
  }
  function label(t,x,y,w,i=0,font=25){box(x-w/2,y-19,w,38,colors[i],7);text(t,x,y,font,white,'center',700,w-10);}
  function row(entries,y,ht=62,x1=12,x2=788,join=true){
    const n=entries.length, gap=join?42:12, w=(x2-x1-gap*(n-1))/n;
    entries.forEach(([key,t,a],i)=>{
      const x=x1+(w+gap)*i, mid=x+w/2, col=colors[i%4];
      box(x,y-ht/2,w,ht,fills[i%4],10);
      if(key) icon(key,x+ht*.47,y,Math.min(ht*.7,57));
      const cx=mid+(key?ht*.41:0),mx=w-(key?ht*.89:9);
      text(t,cx,y-(a?16:0),26,col,'center',690,mx);
      if(a)text(a,cx,y+17,23,ink,'center',560,mx);
      if(join&&i){arrow(x-gap+5,y,x-6,y);if(name==='ports'&&y<100)arrow(x-6,y+15,x-gap+5,y+15);}
    });
  }
  function flow(data,join=true){
    const w=764/data.length;
    data.forEach(([key,title,sub],i)=>{
      let x=18+w*(i+.5);
      if(key) icon(key,x,h*.25,Math.min(72,h*.35));
      text(title,x,h*.575,27,colors[i%4],'center',700,w-6);
      text(sub,x,h*.812,24,ink,'center',550,w-5);
      if(join&&i)arrow(x-w/2-34,h*.26,x-w/2+34,h*.26);
      if(i&&!join)edge(x-w/2,h*.12,x-w/2,h*.88,line,2);
    });
  }
  function grid(arr,x,y,d,cols=3){
    arr.forEach((k,i)=>{
      let cx=x+(i%cols)*d,cy=y+Math.floor(i/cols)*d,sz=d-4;
      let tone=({bus:green,controller:blue,link:violet,coil:gold})[k];
      box(cx-sz/2,cy-sz/2,sz,sz,k==='air'?'#fff7d9':'#eff5f8',3,tone||line,tone?4:1);
      if(k)icon(k,cx,cy,sz-(tone?7:4));
    });
  }
  if(name==='chapter'){
    c.scale(2,2);
    function region(x,y,w,height,col,title,dx=14){
      box(x,y,w,height,'#fffef7',7,'#acbabb',1);
      box(x+1,y+1,w-2,34,col,6);box(x+1,y+27,w-2,9,col);
      text(title,x+dx,y+19,15,white,'left',700);
    }
    region(35,203,397,277,'#134c69','AE 自动合成',54);
    region(448,203,397,277,'#4d4474','仓储与物流');
    region(35,488,250,169,'#155649','建造工具');
    region(310,488,260,169,'#84461c','电力管理');
    region(595,488,250,169,'#154868','传送门');
    text('聚合存储器',830,222,12,white,'right');text('下单与发料',417,222,12,white,'right');
    box(584,241,256,234,'#efeffb',6,'#c4bed9',1);
    box(39,297,313,180,'#edf4f7',5,'#c9dbe1',1);
    box(39,526,154,127,'#eaf4ed',5,'#cddad1',1);
    box(600,528,240,124,'#edf4f7',5,'#c9dbe1',1);
    edge(261,246,261,293,line,1);edge(322,587,559,587,line,1);
    const names={
      A01:'结构终端',A02:'线圈玻璃',A03:'调整尺寸',A04:'替换拆除',A05:'填充范围',A06:'旋转复制',
      B01:'原料加号',B02:'集成样板',B03:'打包胶带',B04:'库存转存',B05:'原料改名',B06:'改名样板',
      C01:'下单优化',C02:'排查循环',C03:'定位样板',C04:'协处理器',C05:'批量投料',C06:'卡片位置',
      D01:'批量限制',D02:'阻挡模式',D03:'数量限制',D04:'种类限制',D05:'接口 P2P',D06:'批次均分',D07:'两种轮询',D08:'出口限量',
      E01:'混合存储',E02:'混合输入',E03:'自动选料',E04:'混合输出',E05:'输出防丢',E06:'检测清空',E07:'装配线接线',
      F00:'谐振外壳',F01:'聚合器主机',F02:'端口选择',F03:'吸收元件',F04:'共享容量',F05:'退回元件',F06:'输出筛选',F07:'搬迁库存',
      G01:'无线线缆',G02:'供电排查',G03:'调试负载',G04:'按颜色限功',G05:'聚变供电',
      H01:'传送门主机',H02:'外观与声音',H03:'复制设置',H04:'门内画面',H05:'画质设置',
      R08:'ME 驱动器',R09:'LuV 机壳',R12:'首次聚变',R13:'ME 接口',R15:'进阶发信器'
    };
    const nodes={...book.references,...Object.fromEntries(book.quests.map(q=>[q.key,q]))};
    for(const [k,title] of Object.entries(names)){
      const {x,y}=nodes[k];
      const before=['C03','D04','D08','F00','A01','A05'].includes(k);
      const cy=y+(before?-20:23)+({F01:4,C01:4,A01:-2,D08:1,B06:-3,C03:1,G01:1,H01:2}[k]||0);
      const hub={F01:violet,C01:blue,H01:blue,A01:green,G01:gold}[k];
      if(hub)box(x-title.length*6-4,cy-8.5,title.length*12+8,17,hub,4);
      text(title,x,cy,11.6,hub?white:k[0]==='R'?'#653710':'#102132','center',720);
    }
    return canvas.toDataURL();
  }

  box(2,2,796,h-4,'#fbfdff',14,'#93abb9',3);
  function tracks(top,items,extra=false){
    text(top,400,31,27,ink);
    const step=(h-57)/items.length;
    items.forEach(([a,b,d],i)=>{
      const y=50+(i+.5)*step;
      box(15,y-step/2+3,770,step-6,fills[i%4],6);
      text(a,32,y,24,colors[i%4],'left',700,222);
      text(b,extra?394:460,y,25,ink,'center',610,extra?302:390);
      text(d,768,y,24,colors[i%4],'right',690,extra?207:144);
    });
  }
  const repeat=(n,key='shell')=>Array(n).fill(key);
  switch(name){
    case 'guide':
      flow([['tool','建造多方块','高级结构终端'],['core','分配原料','ME 接口 P2P'],['controller','合并库存','聚合存储器'],['gate','跨维度传送','传送门投影主机']],false);
      break;
    case 'terminal':
      flow([['tool','潜行右键空气','选择「建造」'],['machine','右键主机','检查结构投影'],['tool','潜行右键主机','放置备好的方块']]);
      break;
    case 'coil': case 'remove':{
      function ring(cx,after){
        grid([0,1,2,3,4,5,6,7,8].map(i=>i===4?'air':after||i<4?'coil':''),cx-41,36,41);
      }
      if(name==='coil'){
        ring(154,false);ring(646,true);
        text('已有 4 个线圈',154,169);text('补齐同一等级',646,169);text('自动',400,72,28,blue);arrow(270,106,530,106);
      }else tracks('先停机，再潜行右键主机', [['仅替换线圈','取回旧线圈','仓室不动'],['拆除并保留仓室','拆下结构外壳','仓室不动'],['拆除且不保留仓室','先清空仓室','只留主机']],true);
      break;
    }
    case 'repeat':
      for(let i=0;i<2;i++){
        const x=165+i*470;
        for(let j=0;j<4+i;j++)box(x-51,120-j*24,102,21,j===4?'#f4b049':j%2?'#366894':'#437eac',3);
        icon('machine',x,126,36);text(i?'投影增加一段':'原投影',x,166,25);
      }
      text('重复次数 +1',400,58,27,blue);arrow(266,94,534,94);break;
    case 'range':case 'rotate':{
      function area(x,y,rotation){
        c.save();c.translate(x,y);c.rotate(rotation);
        for(let j=1;j<=4;j++)for(let k=0;k<3;k++)
          box(-k*39-18,-j*39-18,36,36,k===0&&j===1?'#ffcc6c':'#bfe4f7',3,k===0&&j===1?gold:blue,2);
        icon('filler',0,0,37);c.restore();
      }
      if(name==='range'){
        area(209,220,0);
        text('前方',170,24,24,blue);arrow(75,199,75,44);text('深 4',38,117,23,blue);
        arrow(304,181,235,181,gold);text('起点',313,181,25,gold,'left');
        text('填充机',246,220,24,ink,'left');edge(392,20,392,234,line,3);
        text('俯视图  /  每层 12 格',590,46,28,ink);
        text('宽 -3     向左共 3 格',590,102,26,blue);
        text('深   4     向前共 4 格',590,151,26,blue);
        text('高   2     共铺 2 层',590,200,26,blue);
      }else{
        area(174,180,0);area(554,137,Math.PI/2);
        text('朝前',268,49,26,blue);text('朝右',648,179,26,blue);
        text('顺时针 90°',382,69,26,blue);arrow(272,111,485,111);
      }
      break;
    }
    case 'plus':
      icon('Fe',119,89,94);label('+',171,53,42,1,34);
      text('有加号',276,55,28,green,'left');text('网络中有这种原料的样板',437,55,25,ink,'left');
      text('仍缺料',276,122,28,gold,'left');text('沿样板往上查原料库存',437,122,25,ink,'left');break;
    case 'patterns':
      grid(repeat(36,'paper'),43,33,42,9);arrow(440,99,519,99);
      icon('pattern',614,70,82);icon('iface',725,70,79);
      text('4 行 × 9 列',215,197,25);text('集成样板放进接口',623,146,26,blue);text('只占 1 个样板槽',623,188,25);break;
    case 'tape':flow([['tape','潜行右键接口','对准要搬的那一面'],['pack','捡起包装物','样板和卡一起带走'],['iface','右键新位置','检查朝向并接线']]);break;
    case 'transfer':flow([['chest','原容器','潜行右键'],['screen','绑定的 ME 网络','按可用空间转入'],['drive','从终端核对','剩下的留在原处']]);break;
    case 'foil':flow([['foil','第 1 个输入位置','镓箔'],['foil','第 2 个输入位置','重命名1'],['foil','第 3 个输入位置','重命名2']],false);break;
    case 'rename':
      for(let i=0;i<2;i++)row([['foil','镓箔'],['machine','成型机 '+(i+1),'重命名'+(i+1)],['tag','重命名'+(i+1)]],60+110*i,90);
      break;
    case 'optimizer':flow([['screen','下单的终端','在这里发起订单'],['cable','同一张 ME 网','不额外占用频道'],['core','下单优化元件','每张网只接 1 个']]);break;
    case 'cycle':
      icon('Fe',117,90,92);box(629,49,82,82,'#acbcc8',5,'#506678',4);box(638,57,64,12,white);
      text('9 个铁锭',117,162);text('1 个铁块',670,162);
      arrow(213,67,577,67);arrow(577,134,213,134,red);
      text('压成铁块',395,36,25,blue);text('拆回铁锭，形成循环',395,168,25,red);break;
    case 'cpu':
      flow(['16,384','65,536','262,144','1,048,576'].map((t,i)=>['cpu'+i,t+' 核',['UIV','UMV','UXV','MAX'][i]+' 电路 × 2']),false);break;
    case 'batches':
      text('10,000 套订单   /   4,096 并行',400,34,28);
      [4096,4096,1808].forEach((n,i)=>{
        const w=760*n/10000,x=20+4096*i*.076;
        box(x,69,w-4,54,colors[i],5);text(n.toLocaleString('en-US'),x+w/2,96,27,white);
        text('第 '+(i+1)+' 批',x+w/2,149,24);
      });break;
    case 'cards':
      [['sender','发送接口','batch','限制批量发配卡','每批发几套'],['iface','接收接口','qty','数量限制卡 + 高级阻挡卡','何时补料'],['storage','存储总线','kind','种类限制卡','能放哪一种']].forEach(([k,t,card,b,d],i)=>{
        const y=52+87*i;
        box(12,y-38,776,76,fills[i],9);icon(k,55,y,53);text(t,99,y,25,colors[i],'left');
        icon(card,268,y,49);text(b,303,y,23,ink,'left',650,304);text(d,770,y,24,colors[i],'right');
      });break;
    case 'limits':tracks('每套需要 4 个铁锭和 250 mB 水',[['铁锭上限','32 ÷ 4','8 套'],['水量上限','2,500 ÷ 250','10 套'],['样板套数上限','取三项中的最小值','6 套']]);break;
    case 'blocking':tracks('发送接口开阻挡，接收接口装高级阻挡卡',[['严格阻挡','每次发料前','检查库存'],['智能阻挡','同配方接着发','可能跳过检查'],['智能阻挡','切换配方','检查库存']],true);break;
    case 'threshold':flow([['chest','当前 90 件','小于 100，放行'],['Fe','本批再进 64 件','90 + 64 = 154'],['off','下次检查','达到阈值，拦截']]);break;
    case 'kind':flow([['storage','目标为空','第一种可以写入'],['Fe','已存入铁锭','能存铁，不能存水'],['water','铁锭全部取出','现在可以存水']]);break;
    case 'tunnel':
      icon('paper',80,112,65);text('加工样板',80,180,25);arrow(136,112,196,112);
      icon('p2p',250,112,77);text('输入端',250,180,25,blue);text('模式在此设置',250,220,23,blue);
      edge(297,112,380,112);edge(380,61,380,195);
      for(let i=0;i<2;i++){
        const y=61+i*134;arrow(380,y,452,y);icon('p2p',500,y,67);
        arrow(550,y,627,y);icon('iface',693,y,66);
        text('输出端 '+(i+1),500,y+56,24,gold);text('接收接口 '+(i+1),693,y+56,24,violet);
      }
      text('同频',338,82,22);break;
    case 'share':
      text('同一批 10 套，分给 4 个出口',400,31,27);
      [3,3,2,2].forEach((n,i)=>{
        const x=109+i*193;label('出口 '+(i+1),x,82,148,i);
        for(let j=0;j<n;j++)icon('paper',x+(j-(n-1)/2)*46,135,44);
        text(n+' 套',x,169,22);
      });break;
    case 'round':
      text('按优先级排列   A ＞ B ＞ C   /   三个出口都空闲',400,32,26);
      ['接续上次','顺序优先'].forEach((t,i)=>{
        const y=90+i*70; text(t,100,y,27,colors[i]);
        for(let j=0;j<3;j++){
          const x=272+j*210;label('第 '+(j+1)+' 批给 '+(i?'A':'ABC'[j]),x,y,159,i?0:j,23);
          if(j)arrow(x-125,y,x-86,y);
        }
      });break;
    case 'split':tracks('顺序优先   /   A 每批限 5 套，B 不限量',[['CPU 发料方式','A 共收到','B 共收到'],['1 批 × 20 套','5 套','15 套'],['4 批 × 5 套','20 套','0 套']]);break;
    case 'bridge':
      label('A 网',162,42,243);label('B 网',636,42,243,2);
      edge(77,115,305,115,blue,10);edge(495,115,722,115,violet,10);
      [ ['cable','线缆'],['storage','二合一存储总线'],['iface','二合一接口'],['cable','线缆'] ].forEach(([k,t],i)=>{
        let x=[85,288,515,717][i];icon(k,x,115,78);text(t,x,182,25,i<2?blue:violet);
      });
      arrow(349,105,457,105,green);arrow(457,130,349,130,green);
      text('总线贴着接口，线缆分属两张网',400,218,23);break;
    case 'slots':
      grid(['Fe','Cu','water',...repeat(13,'')],52,70,46,8);
      text('共用 16 个标记槽',579,48,28,blue);
      text('铁锭、铜锭、水各占一格',579,100,24);
      text('还能标记 13 种',579,153,26,green);break;
    case 'pull':
      flow([['drive','独立投料子网','只放所需原料'],['bus','进阶二合一输入','开启自动拉取'],['machine','等待刷新','检查标记和库存']]);break;
    case 'output':
      icon('cell',110,96,91);icon('fluid',684,96,91);
      text('左槽放物品元件',146,178,26,violet);text('右槽放流体元件',654,178,26,blue);
      grid(['cell','fluid'],349,108,102,2);arrow(178,93,284,93,violet);arrow(622,93,512,93,blue);
      text('二合一 ME 输出总线',400,30,25);break;
    case 'overflow':
      for(let i=0;i<4;i++){let x=63+i*105;icon('machine',x,74,60);text('10,000',x,126,24);}
      text('4 台已开工的机器',219,27,24);text('未及时排出的成品',220,169,23);
      arrow(426,96,506,96);
      box(524,21,255,158,fills[3],12);text('额定 16,000 件',651,55,24,gold);
      text('暂存 40,000 件',651,101,27,red);text('新配方等待',651,146,24);break;
    case 'signal':
      label('全部物品 < 2',150,48,227);label('全部流体 < 1 mB',650,48,246,2);
      text('AND',400,48,28);edge(274,48,349,48);edge(449,48,517,48);
      row([['circuit','只剩电路'],['signal','亮灯']],113,49);
      row([['water','还有水'],['off','熄灭']],172,49);break;
    case 'slices':
      ['分配网','存储总线','接收接口','子网存储','输入总线'].forEach((t,i)=>text(t,[67,222,382,542,704][i],30,24,ink));
      edge(67,87,67,231,blue,12);
      for(let i=0;i<3;i++){
        const y=87+i*71;
        edge(67,y,210,y,blue,11);box(313,y-31,472,63,fills[i],8);
        icon('cable',67,y,59);icon('storage',187,y,52);text('优先 '+(3-i),260,y,22,blue);
        arrow(308,y,346,y);icon('iface',381,y,50);edge(410,y,503,y,colors[i],6);
        icon('drive',538,y,52);edge(570,y,635,y,colors[i],6);
        icon('bus',667,y,51);text(['铁锭','铜锭','锡锭'][i],742,y,23,colors[i]);
      }
      text('每行一张独立子网。三根存储总线都装种类限制卡。',400,280,23);break;
    case 'recipe':
      grid(['drive','hull','drive','hull','coil','hull','drive','hull','drive'],64,54,71);
      arrow(262,122,331,122);icon('shell',402,120,106);text('谐振外壳 × 1',399,210,25,blue);
      [['drive','ME 驱动器 × 4'],['hull','LuV 机器方块 × 4'],['coil','超导线圈 × 1']].forEach(([k,t],i)=>{
        icon(k,530,52+73*i,46);text(t,575,52+73*i,24,ink,'left',640,212);
      });break;
    case 'vault':
      text('底层和顶层',118,26,25,ink);
      text('中层',347,26,25,green);
      grid(repeat(9),59,76,59);
      grid(['bus','controller','shell','link','air',...repeat(4)],288,76,59);
      edge(476,17,476,215,line,2);
      [['controller','主机，正面朝图上方'],['bus','普通 GT 输入总线'],['link','ME 存储链接仓'],['shell','ME 谐振外壳']].forEach(([k,t],i)=>{
        const y=38+53*i;icon(k,519,y,43);text(t,555,y,24,ink,'left',660,234);
      });
      break;
    case 'ports':
      row([['controller','聚合器'],['link','ME 链接仓','双向存取'],['screen','直接访问库存']],60,92);
      row([['controller','聚合器'],['outbus','专用输出总线','单向导出'],['drive','转到目标网']],165,92);break;
    case 'cells':
      flow([['cell','普通存储元件','可以带着库存'],['bus','GT 输入总线','主机开启自动吸收'],['controller','元件明细','查看新增容量']]);break;
    case 'capacity':
      text('1 字节可以分成 8 份',400,32,28);
      grid(['Fe',...repeat(7,'water')],134,105,76,8);
      text('铁锭 × 1',110,180,26,gold);text('剩余 7 份 × 256 mB = 1,792 mB 水',493,180,25,blue);break;
    case 'eject':
      flow([['controller','打开元件明细','选择型号和数量'],['outbus','GT 物品输出总线','预留空位'],['cell','取回空元件','库存仍在主机内']]);break;
    case 'filter':
      grid(['water',...repeat(35,'')],43,52,40,9);
      text('先标记，再接线',579,58,29,blue);icon('water',464,121,55);
      text('只标水，只排水',624,117,24);text('无筛选会尝试排空库存',578,180,24,red);break;
    case 'wire':
      ['电源','输入端','输出端','能源仓'].forEach((t,i)=>{
        const x=[98,185,615,702][i];
        icon(['power','input','output','machine'][i],x,109,87);
        text(t,x,180,23,ink);
      });
      text('蓝色箭头面贴电源',141,35,25,blue);text('金色箭头面贴能源仓',651,35,25,gold);
      text('同一频道',400,80,29);arrow(248,111,555,111,green);
      text('两组均为正面相贴，图中展开显示各自的工作面',400,219,23);break;
    case 'channel':flow([['input','一个输入','电源接这里'],['output','第一个输出','优先取得所需电流'],['output','第二个输出','使用剩余电流']],false);break;
    case 'meter':flow([['power','供电端','检查线缆耐压'],['cable','导线','接负载的输入面'],['meter','调试负载','启动后持续耗电']]);break;
    case 'power':
      flow([['red','红色输入组','1 A UEV'],['green','绿色输入组','16 A UMV'],['grey','无色输入组','填 0，自动']],false);break;
    case 'fusion':
      tracks('示例：分开供应两组原料',[['常驻组','限制运行功率','持续供料'],['订单组','允许更高功率','按订单供料'],['需要切换时','暂停常驻原料','等当前配方结束']],true);break;
    case 'portal':case 'copy':{
      const copy=name==='copy';
      icon('gate',118,h*.43,84);icon('gate',682,h*.43,84);
      text('工厂',118,26,25);text('矿场',682,26,25);
      text('频率 01',118,h-36,27,blue);text(copy?'频率 02':'频率 01',682,h-36,27,violet);
      if(copy){
        icon('stick',400,76,58);arrow(198,83,349,83);arrow(448,83,600,83);
        text('左键读取',267,39,23);text('右键粘贴',531,39,23);
        text('目标频率保持不变',400,147,26,green);
      }else{
        text('两端都应用并展开',400,55,26);arrow(212,94,587,94);arrow(588,125,212,125,violet);
        text('出口朝向由到达站决定',400,179,24,blue);
      }
      break;
    }
    case 'shapes':
      for(let i=0;i<3;i++){
        const x=146+254*i;
        c.lineWidth=7;c.strokeStyle=colors[i];c.fillStyle=fills[i];c.beginPath();
        if(i)c.arc(x,74,52,0,Math.PI*2);else c.rect(x-67,24,134,100);
        c.fill();c.stroke();
        if(i===2){c.fillStyle=white;c.beginPath();c.arc(x,74,22,0,Math.PI*2);c.fill();c.stroke();}
        text(['矩形','圆形','环形'][i],x,152,25,colors[i]);text(['宽度和高度','半径','内圈和外圈'][i],x,185,23);
      }break;
    case 'view':tracks('离门中心 16 格以内时显示目的地',[['实时','随观察位置变化','有视差'],['快照','固定朝出口前方','每 200 tick 更新'],['没有画面','检查频率和区块','两端都要开门']],true);break;
    case 'quality':tracks('传送设置   /   每扇门单独保存',[['实时模式','FPS 自动','分辨率自动'],['多门同屏示例','30 FPS','长边 1,024 像素'],['快照模式','固定刷新间隔','可调分辨率']],true);break;
    default:throw Error(name);
  }
  return canvas.toDataURL();
};
