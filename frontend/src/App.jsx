import { useEffect, useMemo, useRef, useState } from 'react';
import { Link, Navigate, Outlet, Route, Routes, useLocation, useNavigate, useOutletContext, useParams, useSearchParams } from 'react-router-dom';
import QRCode from 'qrcode';
import api, { errorMessage } from './api';
import { useAuth } from './state';

const money = (value) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 0, maximumFractionDigits: 2 }).format(Number(value || 0));
const FALLBACK_IMAGE = 'https://images.unsplash.com/photo-1494438639946-1ebd1d20bf85?auto=format&fit=crop&w=900&q=80';
const asset = (url) => url || FALLBACK_IMAGE;
const fallbackImg = (e) => { if (e.currentTarget.src !== FALLBACK_IMAGE) e.currentTarget.src = FALLBACK_IMAGE; };
const MAX_CART_QTY = 20;
function useNotice() { return useOutletContext()?.notify || (() => {}); }

function Icon({ name, size = 19 }) {
  const common = { width: size, height: size, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 1.7, strokeLinecap: 'round', strokeLinejoin: 'round', 'aria-hidden': true };
  const paths = {
    bag: <><path d="M5 8h14l-1 12H6L5 8Z"/><path d="M9 9V6a3 3 0 0 1 6 0v3"/></>,
    search: <><circle cx="10.8" cy="10.8" r="6.5"/><path d="m16 16 4.2 4.2"/></>,
    arrow: <><path d="M4 12h15"/><path d="m13 6 6 6-6 6"/></>,
    plus: <><path d="M12 5v14M5 12h14"/></>,
    close: <><path d="m6 6 12 12M18 6 6 18"/></>,
    user: <><circle cx="12" cy="8" r="3.5"/><path d="M5 20c.6-3.4 3-5 7-5s6.4 1.6 7 5"/></>,
    leaf: <><path d="M20 4c-7 0-13 2-13 9a5 5 0 0 0 5 5c7 0 9-7 8-14Z"/><path d="M4 21c2-5 6-8 12-11"/></>,
    check: <path d="m5 12 4.5 4.5L19 7"/>,
  };
  return <svg {...common}>{paths[name] || paths.arrow}</svg>;
}

function Layout() {
  const { user, signOut, cartCount } = useAuth();
  const [notice, setNotice] = useState(null);
  const [categories, setCategories] = useState([]);
  const [query, setQuery] = useState('');
  const noticeTimer = useRef(null);
  const navigate = useNavigate();
  const location = useLocation();
  const activeCategory = new URLSearchParams(location.search).get('categoryId') || '';
  const notify = (message, type = 'success') => {
    setNotice({ message, type });
    if (noticeTimer.current) window.clearTimeout(noticeTimer.current);
    noticeTimer.current = window.setTimeout(() => setNotice(null), 3200);
  };
  useEffect(() => { api.get('/categories').then(r => setCategories(r.data)).catch(() => {}); }, []);
  useEffect(() => () => { if (noticeTimer.current) window.clearTimeout(noticeTimer.current); }, []);
  useEffect(() => { setQuery(new URLSearchParams(location.search).get('q') || ''); }, [location.pathname, location.search]);
  const search = (event) => { event.preventDefault(); navigate(`/products?q=${encodeURIComponent(query.trim())}`); };
  return <div className="app-shell">
    <div className="announcement">Founded by Tejas BV <span>·</span> Free delivery over ₹999 <span>·</span> 175+ Products in INR</div>
    <header className="site-header">
      <Link className="wordmark" to="/" aria-label="Common Thread by Tejas BV home"><span className="wordmark-mark"><Icon name="leaf" size={21}/></span><span>common<span className="wordmark-light">thread</span></span></Link>
      <nav className="main-nav"><Link to="/products">Shop all</Link><a href="#about">Our point of view</a>{user?.role === 'ADMIN' && <Link to="/admin">Studio</Link>}</nav>
      <div className="header-actions">
        <form className="header-search" onSubmit={search}><Icon name="search" size={17}/><input aria-label="Search products" placeholder="Search Nike, Zara, Apple, watches..." value={query} onChange={e=>setQuery(e.target.value)}/></form>
        {user ? <Link className="header-user" to={user.role === 'ADMIN' ? '/admin' : '/profile'}><Icon name="user"/><span>{user.name.split(' ')[0]}</span></Link> : <Link className="header-user" to="/login"><Icon name="user"/><span>Sign in</span></Link>}
        <Link className="bag-link" to="/cart" aria-label={`Shopping bag, ${cartCount} items`}><Icon name="bag"/><span className="bag-count">{cartCount}</span></Link>
      </div>
    </header>
    {categories.length > 0 && <nav className="category-strip" aria-label="Shop by category">
      <Link className={`cat-strip-link ${location.pathname === '/products' && !activeCategory ? 'active' : ''}`} to="/products">All Products</Link>
      {categories.map(c => <Link key={c.id} className={`cat-strip-link ${activeCategory === c.id ? 'active' : ''}`} to={`/products?categoryId=${c.id}`}>{c.name}</Link>)}
    </nav>}
    <main><Outlet context={{ notify, categories }}/></main>
    <footer id="about" className="site-footer"><div className="footer-brand"><Link className="wordmark" to="/"><span className="wordmark-mark"><Icon name="leaf" size={20}/></span><span>common<span className="wordmark-light">thread</span></span></Link><p>Everyday goods, considered.<br/>Founded &amp; curated by Tejas BV.</p></div><div className="footer-links"><div><span className="footer-label">Explore</span><Link to="/products">Shop all</Link><Link to="/orders">Your orders</Link></div><div><span className="footer-label">Your account</span><Link to={user?'/profile':'/login'}>Profile &amp; addresses</Link>{user&&<button className="link-button" onClick={()=>{signOut();notify('You are signed out.');navigate('/');}}>Sign out</button>}</div><div className="footer-note">Founded by<br/>Tejas BV.</div></div><div className="footer-bottom"><span>© 2026 Common Thread · Founded by Tejas BV</span><span>Prices in INR (₹). Payments in this demo are simulated.</span></div></footer>
    {notice&&<div className={`toast toast-${notice.type}`} role="status"><span className="toast-dot"/>{notice.message}<button onClick={()=>setNotice(null)} aria-label="Dismiss"><Icon name="close" size={15}/></button></div>}
  </div>;
}

function Guard({ admin = false }) { const { user } = useAuth(); const location = useLocation(); if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />; if (admin && user.role !== 'ADMIN') return <Navigate to="/" replace />; return <Outlet/>; }

function useContinuousProducts({ q = '', categoryId = '', minPrice = '', maxPrice = '', sortField = 'createdAt', sortDir = 'desc', pageSize = 24 }) {
  const [items, setItems] = useState([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [busy, setBusy] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');
  const sentinelRef = useRef(null);

  useEffect(() => {
    let active = true;
    setBusy(true);
    setError('');
    setPage(0);
    api.get('/products', {
      params: {
        q: q || undefined,
        categoryId: categoryId || undefined,
        minPrice: minPrice || undefined,
        maxPrice: maxPrice || undefined,
        sort: sortField,
        direction: sortDir,
        page: 0,
        size: pageSize,
      },
    }).then((r) => {
      if (!active) return;
      setItems(r.data.content);
      setTotalElements(r.data.totalElements);
      setHasMore(r.data.page + 1 < r.data.totalPages);
    }).catch((e) => {
      if (active) setError(errorMessage(e));
    }).finally(() => {
      if (active) setBusy(false);
    });
    return () => { active = false; };
  }, [q, categoryId, minPrice, maxPrice, sortField, sortDir, pageSize]);

  const loadMore = () => {
    if (busy || loadingMore || !hasMore) return;
    const nextPage = page + 1;
    setLoadingMore(true);
    api.get('/products', {
      params: {
        q: q || undefined,
        categoryId: categoryId || undefined,
        minPrice: minPrice || undefined,
        maxPrice: maxPrice || undefined,
        sort: sortField,
        direction: sortDir,
        page: nextPage,
        size: pageSize,
      },
    }).then((r) => {
      setItems((prev) => {
        const seen = new Set(prev.map((x) => x.id));
        return [...prev, ...r.data.content.filter((x) => !seen.has(x.id))];
      });
      setPage(nextPage);
      setTotalElements(r.data.totalElements);
      setHasMore(r.data.page + 1 < r.data.totalPages);
    }).catch((e) => setError(errorMessage(e)))
      .finally(() => setLoadingMore(false));
  };

  useEffect(() => {
    const node = sentinelRef.current;
    if (!node || !hasMore || busy || loadingMore) return;
    const observer = new IntersectionObserver((entries) => {
      if (entries[0]?.isIntersecting) loadMore();
    }, { rootMargin: '420px' });
    observer.observe(node);
    return () => observer.disconnect();
  });

  return { items, totalElements, hasMore, busy, loadingMore, error, loadMore, sentinelRef };
}

function CategoryShelf({ title, eyebrow, category }) {
  const [items, setItems] = useState([]);
  useEffect(() => {
    if (!category?.id) return;
    api.get('/products', { params: { categoryId: category.id, size: 12, sort: 'createdAt', direction: 'desc' } })
      .then((r) => setItems(r.data.content)).catch(() => {});
  }, [category?.id]);
  if (!category || !items.length) return null;
  return <section className="section-wrap shelf-section">
    <div className="section-heading">
      <div><div className="eyebrow">{eyebrow}</div><h2>{title}</h2></div>
      <Link className="text-link" to={`/products?categoryId=${category.id}`}>View all in {category.name} <Icon name="arrow" size={17}/></Link>
    </div>
    <div className="shelf-row">{items.map((p) => <ProductCard key={p.id} product={p}/>)}</div>
  </section>;
}

function Home() {
  const { categories = [] } = useOutletContext() || {};
  const [feedCategory, setFeedCategory] = useState('');
  const feed = useContinuousProducts({ categoryId: feedCategory, pageSize: 20 });
  const findCat = (name) => categories.find((c) => c.name === name);

  return <>
    <section className="hero"><div className="hero-copy"><div className="eyebrow"><span className="eyebrow-line"/> Founded by Tejas BV</div><h1>Every find.<br/><em>One store.</em></h1><p>Nike &amp; Adidas runners, Zara &amp; H&amp;M fashion, Apple tech, Rolex &amp; Fossil watches, kitchenware, and home essentials — curated by Founder Tejas BV in INR.</p><Link className="button button-dark" to="/products">Shop all {feed.totalElements || 175}+ products <Icon name="arrow"/></Link><div className="hero-footnote"><span className="hero-dot"/> Curated by Tejas BV · Free delivery over ₹999</div></div><div className="hero-image"><img src="https://images.unsplash.com/photo-1494438639946-1ebd1d20bf85?auto=format&fit=crop&w=1600&q=90" alt="Warm, carefully styled everyday home objects"/><div className="hero-image-label"><span>Curated by Tejas BV</span><span>Vol. 01 / 26</span></div><div className="hero-stamp">TEJAS BV<br/>FOUNDER<br/>EDIT.</div></div></section>
    <section className="ticker"><span>Founded by Tejas BV</span><i>✳</i><span>Nike · Adidas · Puma</span><i>✳</i><span>Zara · H&amp;M · Levi&apos;s</span><i>✳</i><span>Apple · Samsung · Rolex</span></section>
    {categories.length > 0 && <section className="section-wrap category-hub">
      <div className="section-heading"><div><div className="eyebrow">Shop by department</div><h2>Browse all categories.</h2></div><Link className="text-link" to="/products">Continuous catalog <Icon name="arrow" size={17}/></Link></div>
      <div className="category-hub-grid">{categories.map((c) => <Link className="category-hub-card" key={c.id} to={`/products?categoryId=${c.id}`}><span className="eyebrow">Department</span><strong>{c.name}</strong><p>{c.description}</p><span className="cat-go">Explore <Icon name="arrow" size={14}/></span></Link>)}</div>
    </section>}
    <CategoryShelf eyebrow="Footwear Showcase" title="Shoes — Nike, Adidas, Puma &amp; more." category={findCat('Shoes & Footwear')}/>
    <CategoryShelf eyebrow="Fashion Showcase" title="Dresses &amp; Apparel — Zara, H&amp;M, Levi's." category={findCat('Fashion & Dresses')}/>
    <CategoryShelf eyebrow="Tech &amp; Audio" title="Phones, Laptops &amp; Audio — Apple, Samsung." category={findCat('Electronics & Audio')}/>
    <section className="section-wrap collection-section">
      <div className="section-heading"><div><div className="eyebrow">Continuous Feed · Tejas BV</div><h2>Keep scrolling to discover all.</h2></div><span className="feed-count">Showing {feed.items.length} of {feed.totalElements} items</span></div>
      {categories.length > 0 && <div className="pill-bar"><button className={`filter-pill ${!feedCategory?'active':''}`} onClick={()=>setFeedCategory('')}>All Categories</button>{categories.map(c=><button key={c.id} className={`filter-pill ${feedCategory===c.id?'active':''}`} onClick={()=>setFeedCategory(c.id)}>{c.name}</button>)}</div>}
      {feed.busy ? <div className="skeleton-grid">{[1,2,3,4,5,6,7,8].map(x=><div className="skeleton-card" key={x}/>)}</div> : <ProductGrid products={feed.items}/>}
      <div ref={feed.sentinelRef} className="feed-sentinel">
        {feed.loadingMore && <span className="feed-status">Loading more products···</span>}
        {!feed.loadingMore && feed.hasMore && <button className="button button-outline" onClick={feed.loadMore}>Load more products <Icon name="arrow" size={16}/></button>}
        {!feed.hasMore && feed.items.length > 0 && <span className="feed-status">You&apos;ve reached the end of {feed.totalElements} products · Curated by Tejas BV</span>}
      </div>
    </section>
    <section className="story-band"><div className="story-image"><img src="https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=1200&q=85" alt="Natural materials and calm interiors" loading="lazy"/></div><div className="story-copy"><div className="eyebrow">Founder&apos;s note · Tejas BV</div><h2>Everything you need.<br/><em>One continuous shop.</em></h2><p>Founded by Tejas BV, Common Thread brings together 175+ distinct items across footwear, fashion, electronics, watches, bags, home, kitchen, and wellness.</p><Link className="text-link" to="/products">Browse full catalog <Icon name="arrow" size={17}/></Link><span className="story-index">TEJAS BV · FOUNDER</span></div></section>
  </>;
}

const BRAND_CHIPS = ['Nike', 'Adidas', 'Puma', 'Zara', 'H&M', "Levi's", 'Apple', 'Samsung', 'Rolex', 'Tejas BV'];

function ProductGrid({products=[]}) { if(!products.length)return <div className="empty-state"><span className="empty-icon"><Icon name="leaf" size={24}/></span><h3>Nothing here just yet.</h3><p>Try another category or clear your filters.</p></div>;return <div className="product-grid">{products.map((p)=><ProductCard key={p.id} product={p}/>)}</div>; }
function ProductCard({product:p}) {
  const isStudio = p.imageUrl?.includes('dummyjson.com');
  const off = p.discountPrice && p.price > p.discountPrice ? Math.round((1 - Number(p.discountPrice) / Number(p.price)) * 100) : 0;
  return <Link className="product-card" to={`/products/${p.id}`}><div className={`product-image-wrap ${isStudio ? 'studio-wrap' : ''}`}><img className={`product-image ${isStudio ? 'product-image-studio' : ''}`} src={asset(p.imageUrl)} onError={fallbackImg} alt={p.name} loading="lazy"/>{off > 0 && <span className="product-badge">{off}% OFF</span>}<span className="product-quick">Quick view <Icon name="arrow" size={15}/></span></div><div className="product-meta"><span className="product-category">{p.brand||'Tejas BV'} <span>·</span> {p.category?.name||'Objects'}</span></div><div className="product-title-row"><h3>{p.name}</h3><div className="product-price">{p.discountPrice&&<s>{money(p.price)}</s>}<span>{money(p.effectivePrice)}</span></div></div></Link>;
}

function Products() {
  const { categories = [] } = useOutletContext() || {};
  const [searchParams,setSearchParams]=useSearchParams();
  const q=searchParams.get('q')||'',categoryId=searchParams.get('categoryId')||'',sortParam=searchParams.get('sort')||'newest';
  const minPrice=searchParams.get('minPrice')||'',maxPrice=searchParams.get('maxPrice')||'';
  const sortMap = {
    newest: ['createdAt', 'desc'],
    'price-asc': ['price', 'asc'],
    'price-desc': ['price', 'desc'],
    name: ['name', 'asc'],
  };
  const [sortField, sortDir] = sortMap[sortParam] || sortMap.newest;
  const feed = useContinuousProducts({ q, categoryId, minPrice, maxPrice, sortField, sortDir, pageSize: 24 });
  const set=(key,value)=>setSearchParams(prev=>{const next=new URLSearchParams(prev);if(value)next.set(key,value);else next.delete(key);next.delete('page');return next;});
  const activeCatName = categories.find(c=>c.id===categoryId)?.name;

  return <div className="shop-page">
    <div className="shop-intro"><div className="eyebrow">Common Thread by Tejas BV</div><h1>{q?<>Results for <em>“{q}”</em></>:activeCatName?activeCatName:'All products — Continuous Feed.'}</h1><p>Curated by Founder Tejas BV. Scroll continuously across {feed.totalElements} distinct items.</p></div>
    {categories.length > 0 && <div className="pill-bar"><button className={`filter-pill ${!categoryId?'active':''}`} onClick={()=>set('categoryId','')}>All ({feed.totalElements})</button>{categories.map(c=><button key={c.id} className={`filter-pill ${categoryId===c.id?'active':''}`} onClick={()=>set('categoryId',c.id)}>{c.name}</button>)}</div>}
    <div className="pill-bar brand-bar"><span className="pill-label">Brands:</span><button className={`filter-pill small ${!q?'active':''}`} onClick={()=>set('q','')}>All</button>{BRAND_CHIPS.map(b=><button key={b} className={`filter-pill small ${q.toLowerCase()===b.toLowerCase()?'active':''}`} onClick={()=>set('q',q.toLowerCase()===b.toLowerCase()?'':b)}>{b}</button>)}</div>
    <div className="shop-toolbar"><div className="filter-row"><input aria-label="Minimum price" type="number" min="0" placeholder="Min ₹" value={minPrice} onChange={e=>set('minPrice',e.target.value)}/><span className="filter-dash">—</span><input aria-label="Maximum price" type="number" min="0" placeholder="Max ₹" value={maxPrice} onChange={e=>set('maxPrice',e.target.value)}/>{(categoryId||minPrice||maxPrice||q)&&<button className="clear-filter" onClick={()=>setSearchParams({})}>Clear all <Icon name="close" size={14}/></button>}</div><div className="results-sort"><span>Showing {feed.items.length} of {feed.totalElements}</span><select value={sortParam} onChange={e=>set('sort',e.target.value)} aria-label="Sort products"><option value="newest">Featured / Newest</option><option value="price-asc">Price: Low to High</option><option value="price-desc">Price: High to Low</option><option value="name">Name: A to Z</option></select></div></div>
    {feed.error?<div className="inline-error">{feed.error}</div>:feed.busy?<div className="skeleton-grid">{[1,2,3,4,5,6,7,8].map(x=><div className="skeleton-card" key={x}/>)}</div>:<ProductGrid products={feed.items}/>}
    <div ref={feed.sentinelRef} className="feed-sentinel">
      {feed.loadingMore && <span className="feed-status">Loading more products···</span>}
      {!feed.loadingMore && feed.hasMore && <button className="button button-outline" onClick={feed.loadMore}>Load more products <Icon name="arrow" size={16}/></button>}
      {!feed.hasMore && !feed.busy && feed.items.length > 0 && <span className="feed-status">All {feed.totalElements} items loaded · Founded by Tejas BV</span>}
    </div>
  </div>;
}

function ProductDetails() {
  const {id}=useParams();const [product,setProduct]=useState(null);const [loading,setLoading]=useState(true);const [qty,setQty]=useState(1);const notify=useNotice();const {user,refreshCart}=useAuth();const navigate=useNavigate();
  useEffect(()=>{setLoading(true);setQty(1);api.get(`/products/${id}`).then(r=>setProduct(r.data)).catch(()=>setProduct(null)).finally(()=>setLoading(false));},[id]);
  if(loading)return <div className="page-loading">Finding the details<span className="loading-dots">···</span></div>;if(!product)return <div className="not-found"><div className="eyebrow">That piece moved on</div><h1>We couldn't find it.</h1><Link className="button button-dark" to="/products">Back to the collection</Link></div>;
  const maxQty=Math.min(product.stock,MAX_CART_QTY);
  const add=async()=>{if(!user){navigate('/login',{state:{from:'/cart'}});return;}try{await api.post('/cart/items',{productId:product.id,quantity:qty});await refreshCart();notify('Added to your bag.');}catch(e){notify(errorMessage(e),'error');}};
  const isStudio=product.imageUrl?.includes('dummyjson.com');
  return <div className="detail-page"><div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><Link to="/products">Shop</Link><span>/</span><span>{product.name}</span></div><div className="detail-layout"><div className={`detail-image ${isStudio?'studio-wrap':''}`}><img className={isStudio?'product-image-studio':''} src={asset(product.imageUrl)} onError={fallbackImg} alt={product.name}/><span className="detail-image-note">Common Thread by Tejas BV / Objects for everyday</span></div><div className="detail-copy"><div className="eyebrow">{product.category.name} / {product.brand||'Tejas BV'}</div><h1>{product.name}</h1><div className="detail-price">{money(product.effectivePrice)} {product.discountPrice&&<s>{money(product.price)}</s>}</div><p className="detail-description">{product.description}</p><div className="detail-rule"/><div className="detail-stock"><span className={product.stock?'stock-dot':'stock-dot out'}/>{product.stock?`${product.stock} ready to go`:'Currently out of stock'}</div><div className="purchase-row"><div className="quantity-control"><button onClick={()=>setQty(Math.max(1,qty-1))} aria-label="Decrease quantity" disabled={qty<=1}>−</button><span>{qty}</span><button onClick={()=>setQty(Math.min(maxQty,qty+1))} aria-label="Increase quantity" disabled={qty>=maxQty}>+</button></div><button className="button button-dark add-button" disabled={!product.stock} onClick={add}>Add to bag <span>{money(product.effectivePrice*qty)}</span></button></div><div className="detail-perks"><div><span>01</span><p>Curated by Founder<br/>Tejas BV for daily use.</p></div><div><span>02</span><p>Easy delivery<br/>straight to your door.</p></div></div><div className="detail-footer-note"><Icon name="leaf" size={18}/> Chosen with care by Tejas BV.</div></div></div></div>;
}

function AuthPage({register=false}) {
  const {signIn,busy}=useAuth();const navigate=useNavigate();const location=useLocation();const notify=useNotice();const [error,setError]=useState('');
  const submit=async e=>{e.preventDefault();setError('');const data=Object.fromEntries(new FormData(e.currentTarget));try{await signIn(data,register?'register':'login');navigate(location.state?.from||'/profile',{replace:true});notify(register?'Your account is ready.':'Welcome back.');}catch(err){setError(errorMessage(err));}};
  return <div className="auth-page"><div className="auth-art"><img src="https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=1200&q=85" alt="A calm living space"/><span className="auth-art-caption">Common Thread by Tejas BV — A home for good things.</span></div><div className="auth-form-wrap"><div className="eyebrow">{register?'A good place to start':'Your corner of the shop'}</div><h1>{register?'Make yourself at home.':'Welcome back.'}</h1><p>{register?'Create an account to keep your cart and orders close.':'Sign in to see your saved pieces and recent orders.'}</p><form className="form-stack" onSubmit={submit}>{register&&<label>Your name<input required name="name" autoComplete="name" maxLength="120"/></label>}<label>Email address<input required type="email" name="email" autoComplete="email"/></label><label>Password<input required type="password" name="password" minLength={register?10:1} autoComplete={register?'new-password':'current-password'}/>{register&&<small>At least 10 characters.</small>}</label>{error&&<div className="inline-error">{error}</div>}<button className="button button-dark full-button" disabled={busy}>{busy?'One moment…':register?'Create account':'Sign in'} <Icon name="arrow"/></button></form><div className="auth-switch">{register?'Already have an account?':'New around here?'} <Link to={register?'/login':'/register'}>{register?'Sign in':'Create an account'}</Link></div><div className="safe-note"><Icon name="leaf" size={17}/> Your details are yours. We keep them secure.</div></div></div>;
}

function CartPage() {
  const [cart,setCart]=useState(null);const [busy,setBusy]=useState(true);const [error,setError]=useState('');const notify=useNotice();const {refreshCart}=useAuth();const navigate=useNavigate();
  const load=()=>api.get('/cart').then(r=>setCart(r.data)).catch(e=>setError(errorMessage(e))).finally(()=>setBusy(false));useEffect(()=>{load();},[]);
  const update=async(item,quantity)=>{try{const {data}=await api.put(`/cart/items/${item.id}`,{quantity});setCart(data);refreshCart();}catch(e){notify(errorMessage(e),'error');}};
  const remove=async(item)=>{try{const {data}=await api.delete(`/cart/items/${item.id}`);setCart(data);refreshCart();notify('Removed from your bag.');}catch(e){notify(errorMessage(e),'error');}};
  if(busy)return <div className="page-loading">Gathering your things<span className="loading-dots">···</span></div>;
  return <div className="cart-page section-wrap"><div className="eyebrow">Your edit / Your bag</div><h1>A few good things.</h1>{error?<div className="inline-error">{error}</div>:!cart?.items.length?<div className="empty-cart"><div className="empty-bag"><Icon name="bag" size={30}/></div><h2>Your bag is taking a breather.</h2><p>Good things are just around the corner.</p><Link className="button button-dark" to="/products">Find something good <Icon name="arrow"/></Link></div>:<div className="cart-layout"><div className="cart-list">{cart.items.map(item=><article className="cart-row" key={item.id}><Link to={`/products/${item.productId}`} className="cart-thumb"><img src={asset(item.imageUrl)} onError={fallbackImg} alt=""/></Link><div className="cart-item-info"><Link to={`/products/${item.productId}`} className="cart-item-name">{item.name}</Link><span className="cart-item-detail">Objects for everyday</span><div className="cart-mobile-price">{money(item.unitPrice)}</div><div className="cart-row-bottom"><div className="quantity-control small"><button onClick={()=>update(item,item.quantity-1)} aria-label="Decrease quantity">−</button><span>{item.quantity}</span><button onClick={()=>update(item,item.quantity+1)} aria-label="Increase quantity" disabled={item.quantity>=Math.min(item.availableStock,MAX_CART_QTY)}>+</button></div><button className="remove-link" onClick={()=>remove(item)}>Remove</button></div></div><div className="cart-line-price"><span>{money(item.lineTotal)}</span>{item.listPrice>item.unitPrice&&<small>Saved {money((item.listPrice-item.unitPrice)*item.quantity)}</small>}</div></article>)}</div><aside className="summary-card"><div className="summary-heading"><span>Your order</span><span>{cart.items.reduce((s,i)=>s+i.quantity,0)} pieces</span></div><div className="summary-line"><span>Subtotal</span><span>{money(cart.subtotal)}</span></div>{cart.savings>0&&<div className="summary-line summary-saved"><span>Your savings</span><span>− {money(cart.savings)}</span></div>}<div className="summary-line"><span>Delivery</span><span className="summary-free">Calculated next</span></div><div className="summary-total"><span>Estimated total</span><strong>{money(cart.total)}</strong></div><button className="button button-dark full-button" onClick={()=>navigate('/checkout')}>Continue to checkout <Icon name="arrow"/></button><p className="summary-note"><Icon name="leaf" size={15}/> Razorpay &amp; UPI / Card gateway with HMAC verification.</p></aside></div>}</div>;
}

const emptyAddress={recipient:'',line1:'',line2:'',city:'',state:'',postalCode:'',country:''};
function AddressForm({onSave,submitLabel='Save address'}) {const [values,setValues]=useState(emptyAddress);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const change=e=>setValues({...values,[e.target.name]:e.target.value});const submit=async e=>{e.preventDefault();setBusy(true);setError('');try{await onSave(values);setValues(emptyAddress);}catch(err){setError(errorMessage(err));}finally{setBusy(false);}};return <form className="address-form" onSubmit={submit}><div className="form-two"><label>Recipient<input name="recipient" required value={values.recipient} onChange={change}/></label><label>Country<input name="country" required value={values.country} onChange={change}/></label></div><label>Address line 1<input name="line1" required value={values.line1} onChange={change}/></label><label>Address line 2 <span className="optional">Optional</span><input name="line2" value={values.line2} onChange={change}/></label><div className="form-three"><label>City<input name="city" required value={values.city} onChange={change}/></label><label>State<input name="state" required value={values.state} onChange={change}/></label><label>Postal code<input name="postalCode" required value={values.postalCode} onChange={change}/></label></div>{error&&<div className="inline-error">{error}</div>}<button className="button button-outline" disabled={busy}>{busy?'Saving…':submitLabel}<Icon name="arrow" size={16}/></button></form>;}
function Checkout() {
  const [addresses,setAddresses]=useState([]);const [cart,setCart]=useState(null);const [selected,setSelected]=useState('');const [payMethod,setPayMethod]=useState('UPI');const [showForm,setShowForm]=useState(false);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const navigate=useNavigate();const notify=useNotice();
  const load=()=>Promise.all([api.get('/addresses'),api.get('/cart')]).then(([a,c])=>{setAddresses(a.data);setCart(c.data);if(a.data[0])setSelected(a.data[0].id);}).catch(e=>setError(errorMessage(e)));useEffect(()=>{load();},[]);
  const addAddress=async values=>{const {data}=await api.post('/addresses',values);setAddresses([data,...addresses]);setSelected(data.id);setShowForm(false);notify('Address saved.');};
  const submit=async()=>{if(!selected){setError('Add or choose a delivery address first.');return;}setBusy(true);setError('');try{const key=crypto.randomUUID();const {data}=await api.post('/orders/checkout',{addressId:selected},{headers:{'Idempotency-Key':key}});await api.post(`/payments/${data.paymentId}/gateway-order`,{method:payMethod});navigate(`/payment/${data.paymentId}?order=${encodeURIComponent(data.orderNumber)}&method=${encodeURIComponent(payMethod)}`);}catch(e){setError(errorMessage(e));}finally{setBusy(false);}};
  const rails=[['UPI','UPI / QR Code','GPay, PhonePe, Paytm or any UPI ID'],['CARD','Card (Test Rail)','Visa, Mastercard & RuPay with HMAC verification'],['NETBANKING','Netbanking','HDFC, ICICI, SBI, Axis & Kotak']];
  return <div className="checkout-page section-wrap"><div className="eyebrow">Your bag / Next step</div><h1>Let&apos;s get it to you.</h1><div className="checkout-layout"><div className="checkout-main"><section className="checkout-step"><div className="step-heading"><span>01</span><div><h2>Delivery address</h2><p>Where should we send your good things?</p></div></div>{addresses.length? <div className="address-options">{addresses.map(a=><label className={`address-option ${selected===a.id?'selected':''}`} key={a.id}><input type="radio" name="address" checked={selected===a.id} onChange={()=>setSelected(a.id)}/><span className="radio-look"/><span><strong>{a.recipient}</strong><small>{a.line1}{a.line2&&`, ${a.line2}`}<br/>{a.city}, {a.state} {a.postalCode}<br/>{a.country}</small></span><Icon name="check" size={17}/></label>)}<button className="text-link add-address-link" onClick={()=>setShowForm(!showForm)}><Icon name="plus" size={16}/>{showForm?'Close':'Add another address'}</button></div>:<div className="address-first"><p>Save a delivery address to continue.</p><button className="text-link" onClick={()=>setShowForm(true)}><Icon name="plus" size={16}/> Add an address</button></div>}{showForm&&<AddressForm onSave={addAddress} submitLabel="Save & use address"/>}</section><section className="checkout-step payment-info"><div className="step-heading"><span>02</span><div><h2>Real-Time Payment Rail</h2><p>Razorpay Test Checkout + HMAC-SHA256 verified gateway.</p></div></div><div className="rail-options">{rails.map(([id,label,desc])=><label key={id} className={`address-option ${payMethod===id?'selected':''}`}><input type="radio" name="payMethod" checked={payMethod===id} onChange={()=>setPayMethod(id)}/><span className="radio-look"/><span><strong>{label}</strong><small>{desc}</small></span><Icon name="check" size={17}/></label>)}</div></section></div><aside className="summary-card checkout-summary"><div className="summary-heading"><span>Your order</span><Link to="/cart">Edit bag</Link></div>{cart?.items?.map(i=><div className="checkout-item" key={i.id}><img src={asset(i.imageUrl)} onError={fallbackImg} alt=""/><span>{i.name}<small>Qty {i.quantity}</small></span><strong>{money(i.lineTotal)}</strong></div>)}<div className="summary-line"><span>Subtotal</span><span>{money(cart?.subtotal)}</span></div><div className="summary-line"><span>Delivery</span><span className="summary-free">Free</span></div><div className="summary-total"><span>Total</span><strong>{money(cart?.total)}</strong></div>{error&&<div className="inline-error">{error}</div>}<button className="button button-dark full-button" disabled={busy||!cart?.items?.length} onClick={submit}>{busy?'Creating gateway order…':'Proceed to pay'} <Icon name="arrow"/></button><p className="summary-note">Server locks inventory &amp; verifies HMAC-SHA256 signature before confirming.</p></aside></div></div>;
}

function loadRazorpayScript() {
  if (window.Razorpay) return Promise.resolve(true);
  return new Promise((resolve) => {
    const script = document.createElement('script');
    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
    script.async = true;
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
}

function UpiQrCode({ uri }) {
  const [src, setSrc] = useState('');
  useEffect(() => {
    let active = true;
    QRCode.toDataURL(uri, { width: 168, margin: 1, errorCorrectionLevel: 'M', color: { dark: '#17281f', light: '#ffffff' } })
      .then((url) => { if (active) setSrc(url); })
      .catch(() => {});
    return () => { active = false; };
  }, [uri]);
  return src ? <img className="real-qr-img" src={src} alt="Scan UPI QR code" width={144} height={144} /> : <div className="real-qr-placeholder">Generating QR…</div>;
}

function PaymentResult() {
  const {paymentId}=useParams();const [params]=useSearchParams();const [payment,setPayment]=useState(null);const [tab,setTab]=useState(params.get('method')||'UPI');const [upiId,setUpiId]=useState('success@razorpay');const [cardNum,setCardNum]=useState('4111 1111 1111 1111');const [cardExp,setCardExp]=useState('12/28');const [cardCvv,setCardCvv]=useState('123');const [cardName,setCardName]=useState('Tejas BV');const [bank,setBank]=useState('HDFC Bank');const [wallet,setWallet]=useState('PhonePe Wallet');const [stage,setStage]=useState('');const [busy,setBusy]=useState(false);const [error,setError]=useState('');const notify=useNotice();const {user,refreshCart}=useAuth();
  useEffect(()=>{
    let active=true;
    api.get(`/payments/${paymentId}`).then(async r=>{
      if(!active)return;
      let current=r.data;
      if(current.status==='PENDING'&&!current.gatewayOrderId){
        const gw=await api.post(`/payments/${paymentId}/gateway-order`,{method:tab});
        current=gw.data;
      }
      if(active)setPayment(current);
    }).catch(e=>{if(active)setError(errorMessage(e));});
    return ()=>{active=false;};
  },[paymentId]);

  useEffect(()=>{
    if(!payment||payment.status!=='PENDING')return;
    const timer=window.setInterval(()=>{
      api.get(`/payments/${paymentId}`).then(async r=>{
        if(r.data.status!=='PENDING'){
          setPayment(r.data);
          await refreshCart();
          notify(r.data.status==='SUCCESS'?'Payment confirmed via real-time webhook.':'Payment declined; stock restored.',r.data.status==='SUCCESS'?'success':'error');
        }
      }).catch(()=>{});
    },2500);
    return ()=>window.clearInterval(timer);
  },[paymentId,payment?.status]);

  const openRazorpay=async()=>{
    setBusy(true);setError('');setStage('Connecting to Razorpay Checkout…');
    try{
      let current=payment;
      if(!current.gatewayOrderId){const r=await api.post(`/payments/${paymentId}/gateway-order`,{method:'RAZORPAY'});current=r.data;setPayment(current);}
      const loaded=await loadRazorpayScript();
      if(!loaded){setError('Could not load Razorpay Checkout script. Check internet access.');setBusy(false);setStage('');return;}
      const rzp=new window.Razorpay({
        key:current.checkoutKeyId,
        amount:Math.round(Number(current.amount)*100),
        currency:'INR',
        name:'Common Thread by Tejas BV',
        description:`Order ${current.orderNumber}`,
        order_id:current.gatewayOrderId,
        prefill:{name:user?.name||'',email:user?.email||''},
        theme:{color:'#2e493b'},
        handler:async(resp)=>{
          setStage('Verifying HMAC-SHA256 payment signature…');
          try{
            const {data}=await api.post(`/payments/${paymentId}/verify`,{
              gatewayOrderId:resp.razorpay_order_id,
              gatewayPaymentId:resp.razorpay_payment_id,
              gatewaySignature:resp.razorpay_signature,
              method:'RAZORPAY'
            });
            setPayment(data);await refreshCart();notify('Payment verified and order confirmed.');
          }catch(err){setError(errorMessage(err));}finally{setBusy(false);setStage('');}
        },
        modal:{ondismiss:()=>{setBusy(false);setStage('');}}
      });
      rzp.on('payment.failed',async(resp)=>{
        setStage('Recording declined payment & restoring inventory…');
        try{const {data}=await api.post(`/payments/${paymentId}/fail`,{gatewayPaymentId:resp?.error?.metadata?.payment_id||null,method:'RAZORPAY',reason:resp?.error?.description||'Declined'});setPayment(data);notify('Payment declined; reserved stock was released.','error');}
        catch(err){setError(errorMessage(err));}finally{setBusy(false);setStage('');}
      });
      rzp.open();
    }catch(e){setError(errorMessage(e));setBusy(false);setStage('');}
  };

  const payViaSandbox=async(outcome)=>{
    setBusy(true);setError('');
    try{
      setStage('Initializing secure gateway session…');
      let current=payment;
      if(!current.gatewayOrderId){const g=await api.post(`/payments/${paymentId}/gateway-order`,{method:tab});current=g.data;setPayment(current);}
      const resolvedOutcome=outcome==='FAILED'||(tab==='UPI'&&upiId.trim().toLowerCase()==='failure@razorpay')?'FAILED':'SUCCESS';
      if(resolvedOutcome==='FAILED'){
        setStage('Bank declined transaction · restoring inventory…');
        const {data}=await api.post(`/payments/${paymentId}/fail`,{method:tab,reason:'Simulated bank decline'});
        setPayment(data);notify('Payment declined; inventory was released.','error');return;
      }
      const last4=cardNum.replace(/\D/g,'').slice(-4)||'1111';
      const detail=tab==='UPI'?upiId:tab==='CARD'?`Card •••• ${last4}`:tab==='NETBANKING'?bank:wallet;
      setStage(`Authorizing ${tab} (${detail})…`);
      const authRes=await api.post(`/payments/${paymentId}/sandbox-authorize`,{outcome:'SUCCESS',method:tab,detail});
      setStage('Verifying HMAC-SHA256 signature on server…');
      const {data}=await api.post(`/payments/${paymentId}/verify`,{
        gatewayOrderId:authRes.data.gatewayOrderId,
        gatewayPaymentId:authRes.data.gatewayPaymentId,
        gatewaySignature:authRes.data.gatewaySignature,
        method:authRes.data.method
      });
      setPayment(data);await refreshCart();notify('Payment verified. Order confirmed!');
    }catch(e){setError(errorMessage(e));}finally{setBusy(false);setStage('');}
  };

  const formatCard=(val)=>val.replace(/\D/g,'').slice(0,16).replace(/(.{4})/g,'$1 ').trim();
  const upiUri=`upi://pay?pa=commonthread.demo@upi&pn=Common%20Thread&am=${Number(payment?.amount||0).toFixed(2)}&cu=INR&tn=${encodeURIComponent(payment?.orderNumber||'Order')}`;
  const validUpi=/^[\w.-]+@[\w.-]+$/.test(upiId.trim());

  return <div className="payment-page">
    <div className="gateway-sheet">
      <div className="gateway-header">
        <div className="gateway-merchant">
          <div className="gateway-logo"><Icon name="leaf" size={18}/></div>
          <div>
            <strong>Common Thread · Tejas BV</strong>
            <span>{payment?.liveGatewayConfigured?'Razorpay Trusted Business':'Verified Checkout · HMAC-SHA256'}</span>
          </div>
        </div>
        <div className="gateway-amount">
          <span>Payable</span>
          <strong>{money(payment?.amount)}</strong>
        </div>
      </div>

      <div className="gateway-meta-bar">
        <span>Order #{params.get('order')||payment?.orderNumber||'—'}</span>
        {payment?.gatewayOrderId&&<span>Session · {payment.gatewayOrderId}</span>}
      </div>

      {error&&<div className="inline-error">{error}</div>}
      {stage&&<div className="gateway-stage"><span className="loading-dots">···</span> {stage}</div>}

      {payment?.status==='PENDING'?(
        payment.liveGatewayConfigured?(
          <div className="gateway-settled">
            <p>Razorpay Test Checkout is active. Click below to open the official UPI, Card &amp; Netbanking modal.</p>
            <button disabled={busy} className="button button-dark full-button" onClick={openRazorpay}>{busy?'Opening Razorpay…':`Pay ${money(payment.amount)} with Razorpay`} <Icon name="arrow"/></button>
            <button type="button" disabled={busy} className="quiet-decline" onClick={()=>payViaSandbox('FAILED')}>Cancel payment &amp; release stock</button>
          </div>
        ):(
          <div className="gateway-split">
            <div className="gateway-sidebar" role="tablist" aria-label="Payment methods">
              {[['UPI','UPI / QR','GPay, PhonePe, Paytm'],['CARD','Cards','Visa, Mastercard, RuPay'],['NETBANKING','Netbanking','All major Indian banks'],['WALLET','Wallets','Amazon Pay, Paytm']].map(([k,title,sub])=>
                <button key={k} type="button" role="tab" aria-selected={tab===k} className={`rail-tab ${tab===k?'active':''}`} onClick={()=>setTab(k)}>
                  <strong>{title}</strong>
                  <small>{sub}</small>
                </button>
              )}
            </div>

            <div className="gateway-workspace">
              {tab==='UPI'&&<div className="gateway-body">
                <div className="upi-qr-card">
                  <UpiQrCode uri={upiUri}/>
                  <div className="upi-qr-copy">
                    <span className="qr-badge">INSTANT UPI</span>
                    <strong>Scan QR with any UPI app</strong>
                    <div className="upi-brand-pills"><span>GPay</span><span>PhonePe</span><span>Paytm</span><span>BHIM</span></div>
                    <a className="upi-open-link" href={upiUri}>Open UPI app on mobile →</a>
                  </div>
                </div>
                <div className="upi-divider"><span>OR PAY USING UPI ID</span></div>
                <label className="gateway-field">
                  <div className="field-label-row"><span>Enter UPI ID / VPA</span>{validUpi&&<span className="vpa-verified">✓ Verified VPA</span>}</div>
                  <input value={upiId} onChange={e=>setUpiId(e.target.value)} placeholder="success@razorpay"/>
                </label>
                <div className="upi-apps">{['success@razorpay','commonthread.demo@upi','failure@razorpay'].map(v=><button key={v} type="button" className={`filter-pill small ${upiId===v?'active':''}`} onClick={()=>setUpiId(v)}>{v}</button>)}</div>
              </div>}

              {tab==='CARD'&&<div className="gateway-body">
                <div className="card-presets">
                  <button type="button" className="filter-pill small" onClick={()=>{setCardNum('4111 1111 1111 1111');setCardExp('12/28');setCardCvv('123');}}>Visa Test Card</button>
                  <button type="button" className="filter-pill small" onClick={()=>{setCardNum('5500 0000 0000 0004');setCardExp('09/29');setCardCvv('456');}}>Mastercard Test</button>
                  <button type="button" className="filter-pill small" onClick={()=>{setCardNum('6070 9800 0000 8899');setCardExp('06/28');setCardCvv('789');}}>RuPay Test</button>
                </div>
                <label className="gateway-field">Card Number<input value={cardNum} onChange={e=>setCardNum(formatCard(e.target.value))} placeholder="4111 1111 1111 1111"/></label>
                <div className="form-two">
                  <label className="gateway-field">Expiry (MM/YY)<input value={cardExp} onChange={e=>setCardExp(e.target.value.slice(0,5))} placeholder="12/28"/></label>
                  <label className="gateway-field">CVV<input type="password" value={cardCvv} onChange={e=>setCardCvv(e.target.value.replace(/\D/g,'').slice(0,4))} placeholder="•••"/></label>
                </div>
                <label className="gateway-field">Name on Card<input value={cardName} onChange={e=>setCardName(e.target.value)} placeholder="Tejas BV"/></label>
                <p className="gateway-hint">Tokenized locally — raw card numbers are never transmitted or stored on the backend.</p>
              </div>}

              {tab==='NETBANKING'&&<div className="gateway-body">
                <span className="field-label-row">Select your bank</span>
                <div className="bank-grid">
                  {[['HDFC Bank','HDFC'],['ICICI Bank','ICICI'],['State Bank of India','SBI'],['Axis Bank','AXIS'],['Kotak Mahindra','KOTAK'],['Yes Bank','YES']].map(([name,code])=>
                    <button key={name} type="button" className={`bank-tile ${bank===name?'active':''}`} onClick={()=>setBank(name)}>
                      <span className="bank-code">{code}</span>
                      <strong>{name}</strong>
                    </button>
                  )}
                </div>
              </div>}

              {tab==='WALLET'&&<div className="gateway-body">
                <span className="field-label-row">Choose a wallet</span>
                <div className="bank-grid">
                  {[['PhonePe Wallet','PP'],['Paytm Wallet','PTM'],['Amazon Pay','APAY'],['Mobikwik','MBK']].map(([name,code])=>
                    <button key={name} type="button" className={`bank-tile ${wallet===name?'active':''}`} onClick={()=>setWallet(name)}>
                      <span className="bank-code">{code}</span>
                      <strong>{name}</strong>
                    </button>
                  )}
                </div>
              </div>}

              <div className="gateway-pay-bar">
                <button disabled={busy||(tab==='UPI'&&!validUpi)} className="button button-dark full-button" onClick={()=>payViaSandbox('SUCCESS')}>
                  {busy?'Verifying Payment…':`Pay ${money(payment.amount)}`} <Icon name="arrow"/>
                </button>
                <button type="button" disabled={busy} className="quiet-decline" onClick={()=>payViaSandbox('FAILED')}>Simulate bank decline</button>
              </div>
            </div>
          </div>
        )
      ):(
        <div className="gateway-receipt">
          <div className={`payment-symbol ${payment?.status==='SUCCESS'?'paid':'failed'}`}><Icon name={payment?.status==='SUCCESS'?'check':'close'} size={26}/></div>
          <h1>{payment?.status==='SUCCESS'?'Payment Successful':'Payment Declined'}</h1>
          <p>{payment?.status==='SUCCESS'?'Your order is confirmed and inventory is locked.':'No charge was made and reserved stock has been restored.'}</p>
          {payment&&<div className="receipt-grid">
            <div><span>Amount</span><strong>{money(payment.amount)}</strong></div>
            <div><span>Method</span><strong>{payment.method}</strong></div>
            <div><span>Payment ID</span><strong>{payment.gatewayPaymentId||payment.reference}</strong></div>
            <div><span>Verification</span><strong>{payment.status==='SUCCESS'?'HMAC-SHA256 Verified ✓':'Declined'}</strong></div>
          </div>}
          <div className="receipt-actions">
            <Link className="button button-dark full-button" to="/orders">View your orders <Icon name="arrow"/></Link>
            <Link className="button button-outline full-button" to="/products">Continue shopping</Link>
          </div>
        </div>
      )}

      <div className="gateway-footer">
        <Icon name="leaf" size={15}/> Secured by 256-bit TLS &amp; HMAC-SHA256 signature verification
      </div>
    </div>
  </div>;
}

function Orders() {
  const [orders,setOrders]=useState([]);const [busy,setBusy]=useState(true);const notify=useNotice();const load=()=>api.get('/orders').then(r=>setOrders(r.data)).catch(e=>notify(errorMessage(e),'error')).finally(()=>setBusy(false));useEffect(()=>{load();},[]);
  const cancel=async id=>{try{await api.patch(`/orders/${id}/cancel`);notify('Order cancelled and inventory restored.');load();}catch(e){notify(errorMessage(e),'error');}};
  return <div className="orders-page section-wrap"><div className="eyebrow">Your account / The paper trail</div><h1>Orders, all in one place.</h1><p className="page-lede">Every good thing you've brought home.</p>{busy?<div className="page-loading">Finding your orders···</div>:orders.length===0?<div className="empty-cart"><div className="empty-bag"><Icon name="bag" size={27}/></div><h2>No orders just yet.</h2><p>When something catches your eye, you'll find it here.</p><Link className="button button-dark" to="/products">Browse the collection <Icon name="arrow"/></Link></div>:<div className="order-stack">{orders.map(o=><article className="order-card" key={o.id}><div className="order-top"><div><span className="order-number">{o.orderNumber}</span><small>{new Date(o.createdAt).toLocaleDateString(undefined,{year:'numeric',month:'long',day:'numeric'})}</small></div><div className="order-statuses"><span className={`status-chip status-${o.status.toLowerCase()}`}>{o.status.toLowerCase()}</span><span className={`status-chip payment-${o.paymentStatus.toLowerCase()}`}>Payment {o.paymentStatus.toLowerCase()}</span></div></div><div className="order-items">{o.items.map(i=><div className="order-item" key={`${o.id}-${i.productId}`}><div><strong>{i.productName}</strong><span>Qty {i.quantity} · {money(i.unitPrice)} each</span></div><strong>{money(i.lineTotal)}</strong></div>)}</div><div className="order-bottom"><div><span>Delivery address</span><p>{o.address}</p></div><div className="order-total"><span>Total</span><strong>{money(o.total)}</strong></div>{['PENDING','CONFIRMED'].includes(o.status)&&<button className="remove-link" onClick={()=>cancel(o.id)}>Cancel order</button>}</div></article>)}</div>}</div>;
}

function Profile() {
  const {user}=useAuth();const [addresses,setAddresses]=useState([]);const [editing,setEditing]=useState(false);const notify=useNotice();const load=()=>api.get('/addresses').then(r=>setAddresses(r.data)).catch(e=>notify(errorMessage(e),'error'));useEffect(()=>{load();},[]);
  const remove=async id=>{try{await api.delete(`/addresses/${id}`);notify('Address removed.');load();}catch(e){notify(errorMessage(e),'error');}};
  const save=async value=>{await api.post('/addresses',value);setEditing(false);notify('Address saved.');load();};
  return <div className="profile-page section-wrap"><div className="eyebrow">Your corner of the shop</div><h1>Good to see you, {user?.name.split(' ')[0]}.</h1><p className="page-lede">A little place for your details and deliveries.</p><div className="profile-layout"><aside className="profile-card"><div className="profile-avatar">{user?.name.slice(0,1).toUpperCase()}</div><h2>{user?.name}</h2><p>{user?.email}</p><span className="profile-member">{user?.role==='ADMIN'?'Founder & Store Admin · Tejas BV':'A Common Thread member'}</span><Link className="button button-outline full-button" to="/orders">Your order history <Icon name="arrow" size={16}/></Link></aside><section className="address-book"><div className="section-heading small"><div><div className="eyebrow">Your details / Delivery</div><h2>Saved addresses</h2></div><button className="button button-outline" onClick={()=>setEditing(!editing)}><Icon name="plus" size={16}/>{editing?'Close':'Add address'}</button></div>{editing&&<AddressForm onSave={save}/ >}{!addresses.length&&!editing?<div className="empty-address"><Icon name="leaf" size={22}/><p>Your next good thing needs somewhere to go.</p></div>:<div className="saved-address-grid">{addresses.map(a=><article className="saved-address" key={a.id}><span className="address-tag">Delivery</span><strong>{a.recipient}</strong><p>{a.line1}{a.line2&&<><br/>{a.line2}</>}<br/>{a.city}, {a.state} {a.postalCode}<br/>{a.country}</p><button className="remove-link" onClick={()=>remove(a.id)}>Remove address</button></article>)}</div>}</section></div></div>;
}

function AdminHome() {
  const [stats,setStats]=useState(null);const [error,setError]=useState('');useEffect(()=>{api.get('/admin/dashboard').then(r=>setStats(r.data)).catch(e=>setError(errorMessage(e)));},[]);
  return <div className="admin-page section-wrap"><div className="eyebrow">Common Thread · Founder Studio (Tejas BV)</div><h1>A clear view of the shop.</h1><p className="page-lede">Founder dashboard for Tejas BV — track stock, customers, and orders in INR.</p>{error&&<div className="inline-error">{error}</div>}<div className="stats-grid">{[['Active pieces',stats?.products??'—'],['Customers',stats?.customers??'—'],['All orders',stats?.orders??'—'],['Awaiting payment',stats?.pendingOrders??'—'],['Paid sales',money(stats?.sales) ]].map(([label,value],i)=><div className={`stat-card ${i===4?'stat-featured':''}`} key={label}><span>{label}</span><strong>{value}</strong><small>{i===4?'Successful mock payments':''}</small></div>)}</div><div className="admin-link-grid"><Link className="admin-link-card" to="/admin/products"><span className="eyebrow">01 / Products</span><strong>Make the edit.</strong><span>Add, update, or retire a piece <Icon name="arrow" size={16}/></span></Link><Link className="admin-link-card" to="/admin/categories"><span className="eyebrow">02 / Categories</span><strong>Keep it considered.</strong><span>Shape the shop's collection <Icon name="arrow" size={16}/></span></Link><Link className="admin-link-card" to="/admin/orders"><span className="eyebrow">03 / Orders</span><strong>See what is moving.</strong><span>Review and update deliveries <Icon name="arrow" size={16}/></span></Link></div><AdminNav/></div>;
}
function AdminNav(){return <div className="admin-subnav"><Link to="/admin">Overview</Link><Link to="/admin/products">Products</Link><Link to="/admin/categories">Categories</Link><Link to="/admin/orders">Orders</Link><Link to="/admin/customers">Customers</Link></div>;}

function AdminProducts() {
  const [products,setProducts]=useState([]);const [categories,setCategories]=useState([]);const [editing,setEditing]=useState(null);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const notify=useNotice();
  const load=()=>Promise.all([api.get('/admin/products'),api.get('/categories')]).then(([p,c])=>{setProducts(p.data);setCategories(c.data);}).catch(e=>setError(errorMessage(e)));useEffect(()=>{load();},[]);
  const submit=async e=>{e.preventDefault();const element=e.currentTarget;setBusy(true);setError('');const form=new FormData(element);const body={name:form.get('name'),description:form.get('description'),price:Number(form.get('price')),discountPrice:form.get('discountPrice')?Number(form.get('discountPrice')):null,brand:form.get('brand')||null,imageUrl:form.get('imageUrl')||null,stock:Number(form.get('stock')),categoryId:form.get('categoryId'),status:form.get('status')||'ACTIVE'};try{if(editing)await api.put(`/products/${editing.id}`,body);else await api.post('/products',body);notify(editing?'Piece updated.':'New piece added.');setEditing(null);element.reset();load();}catch(err){setError(errorMessage(err));}finally{setBusy(false);}};
  const retire=async p=>{if(!window.confirm(`Retire “${p.name}” from the shop?`))return;try{await api.delete(`/products/${p.id}`);notify('Piece retired from the shop.');load();}catch(e){notify(errorMessage(e),'error');}};
  const upload=async(id,file)=>{if(!file)return;const body=new FormData();body.append('image',file);try{await api.post(`/admin/products/${id}/image`,body,{headers:{'Content-Type':'multipart/form-data'}});notify('Product image updated.');load();}catch(e){notify(errorMessage(e),'error');}};
  return <div className="admin-page section-wrap"><AdminNav/><div className="eyebrow">Tejas BV Studio / The collection</div><h1>{editing?'Refine a piece.':'Build the collection.'}</h1><p className="page-lede">The best edit starts with good choices.</p><form className="admin-form" key={editing?.id||'new'} onSubmit={submit}><div className="admin-form-heading"><span>{editing?'Editing':'New piece'}</span>{editing&&<button type="button" className="link-button" onClick={()=>setEditing(null)}>Cancel</button>}</div><div className="form-two"><label>Name<input required name="name" defaultValue={editing?.name||''}/></label><label>Brand<input name="brand" defaultValue={editing?.brand||''}/></label></div><label>Description<textarea required name="description" rows="3" defaultValue={editing?.description||''}/></label><div className="form-three"><label>Price (₹)<input type="number" min="0.01" step="0.01" required name="price" defaultValue={editing?.price??''}/></label><label>Offer price (₹)<input type="number" min="0.01" step="0.01" name="discountPrice" defaultValue={editing?.discountPrice||''}/></label><label>Stock<input type="number" min="0" required name="stock" defaultValue={editing?.stock??0}/></label></div><div className="form-three"><label>Category<select required name="categoryId" defaultValue={editing?.category?.id||''}><option value="" disabled>Choose a category</option>{categories.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></label><label>Status<select name="status" defaultValue={editing?.status||'ACTIVE'}><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label><label>Image URL <span className="optional">or upload below</span><input name="imageUrl" defaultValue={editing?.imageUrl||''}/></label></div>{editing&&<label>Product photo <input type="file" accept="image/png,image/jpeg,image/webp" onChange={e=>upload(editing.id,e.target.files[0])}/><small>PNG, JPEG, or WebP · up to 5 MB</small></label>}{error&&<div className="inline-error">{error}</div>}<button className="button button-dark" disabled={busy}>{busy?'Saving…':editing?'Save changes':'Add to collection'}<Icon name="arrow" size={17}/></button></form><div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Piece</th><th>Category</th><th>Price</th><th>Stock</th><th>Status</th><th>Actions</th></tr></thead><tbody>{products.map(p=><tr key={p.id}><td><div className="admin-piece"><img src={asset(p.imageUrl)} onError={fallbackImg} alt=""/><span><strong>{p.name}</strong><small>{p.brand||'Tejas BV'}</small></span></div></td><td>{p.category.name}</td><td>{money(p.effectivePrice)}</td><td>{p.stock}</td><td><span className={`status-chip status-${p.status.toLowerCase()}`}>{p.status.toLowerCase()}</span></td><td><div className="table-actions"><button className="link-button" onClick={()=>{setEditing(p);window.scrollTo({top:0,behavior:'smooth'});}}>Edit</button><button className="link-button retire-button" onClick={()=>retire(p)}>Retire</button></div></td></tr>)}</tbody></table></div></div>;
}

function AdminCategories() {
  const [categories,setCategories]=useState([]);const [editing,setEditing]=useState(null);const [error,setError]=useState('');const [busy,setBusy]=useState(false);const notify=useNotice();const load=()=>api.get('/categories').then(r=>setCategories(r.data)).catch(e=>setError(errorMessage(e)));useEffect(()=>{load();},[]);
  const submit=async e=>{e.preventDefault();const form=e.currentTarget;setBusy(true);setError('');const values=Object.fromEntries(new FormData(form));try{if(editing)await api.put(`/categories/${editing.id}`,values);else await api.post('/categories',values);notify(editing?'Category updated.':'Category added.');setEditing(null);form.reset();load();}catch(err){setError(errorMessage(err));}finally{setBusy(false);}};
  const remove=async c=>{try{await api.delete(`/categories/${c.id}`);notify('Category removed.');load();}catch(e){notify(errorMessage(e),'error');}};
  return <div className="admin-page section-wrap"><AdminNav/><div className="eyebrow">Studio / Product families</div><h1>Keep the collection clear.</h1><p className="page-lede">Categories help good things find their people.</p><form className="admin-form category-form" key={editing?.id||'new'} onSubmit={submit}><div className="admin-form-heading"><span>{editing?'Edit category':'Add a category'}</span>{editing&&<button type="button" className="link-button" onClick={()=>setEditing(null)}>Cancel</button>}</div><label>Category name<input name="name" required maxLength="80" defaultValue={editing?.name||''}/></label><label>Short description<textarea name="description" rows="2" maxLength="500" defaultValue={editing?.description||''}/></label>{error&&<div className="inline-error">{error}</div>}<button className="button button-dark" disabled={busy}>{busy?'Saving…':editing?'Save category':'Add category'}<Icon name="arrow" size={16}/></button></form><div className="category-admin-list">{categories.map((c,i)=><article className="category-admin-card" key={c.id}><span className="category-number">0{i+1}</span><div><h2>{c.name}</h2><p>{c.description||'A considered collection of everyday things.'}</p></div><div className="table-actions"><button className="link-button" onClick={()=>{setEditing(c);window.scrollTo({top:0,behavior:'smooth'});}}>Edit</button><button className="link-button retire-button" onClick={()=>remove(c)}>Remove</button></div></article>)}</div></div>;
}

function AdminOrders() {
  const [orders,setOrders]=useState([]);const [busy,setBusy]=useState(true);const [error,setError]=useState('');const notify=useNotice();const load=()=>api.get('/admin/orders').then(r=>setOrders(r.data)).catch(e=>setError(errorMessage(e))).finally(()=>setBusy(false));useEffect(()=>{load();},[]);
  const update=async(o,status)=>{try{await api.patch(`/admin/orders/${o.id}/status`,{status});notify(`Order moved to ${status.toLowerCase()}.`);load();}catch(e){notify(errorMessage(e),'error');}};
  const next={CONFIRMED:'PROCESSING',PROCESSING:'SHIPPED',SHIPPED:'DELIVERED'};
  return <div className="admin-page section-wrap"><AdminNav/><div className="eyebrow">Studio / In motion</div><h1>Good things are going places.</h1><p className="page-lede">Every order, from first click to front door.</p>{error&&<div className="inline-error">{error}</div>}{busy?<div className="page-loading">Gathering the orders···</div>:<div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Order</th><th>Customer</th><th>Payment</th><th>Total</th><th>Status</th><th>Next step</th></tr></thead><tbody>{orders.map(o=><tr key={o.id}><td><strong>{o.orderNumber}</strong><small>{new Date(o.createdAt).toLocaleDateString()}</small></td><td>{o.address.split('\n')[0]}</td><td><span className={`status-chip payment-${o.paymentStatus.toLowerCase()}`}>{o.paymentStatus.toLowerCase()}</span></td><td>{money(o.total)}</td><td><span className={`status-chip status-${o.status.toLowerCase()}`}>{o.status.toLowerCase()}</span></td><td>{next[o.status]?<button className="button button-outline table-button" onClick={()=>update(o,next[o.status])}>Mark {next[o.status].toLowerCase()}</button>:'—'}</td></tr>)}</tbody></table>{orders.length===0&&<div className="empty-state"><p>No orders have arrived yet.</p></div>}</div>}</div>;
}

function AdminCustomers() {
  const [customers,setCustomers]=useState([]);const [error,setError]=useState('');useEffect(()=>{api.get('/admin/customers').then(r=>setCustomers(r.data)).catch(e=>setError(errorMessage(e)));},[]);
  return <div className="admin-page section-wrap"><AdminNav/><div className="eyebrow">Studio / The people</div><h1>The community, at a glance.</h1><p className="page-lede">Customer accounts registered with the shop.</p>{error&&<div className="inline-error">{error}</div>}<div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Name</th><th>Email address</th><th>Joined</th><th>Role</th></tr></thead><tbody>{customers.map(c=><tr key={c.id}><td><strong>{c.name}</strong></td><td>{c.email}</td><td>{new Date(c.createdAt).toLocaleDateString()}</td><td><span className="status-chip status-active">{c.role.toLowerCase()}</span></td></tr>)}</tbody></table>{customers.length===0&&<div className="empty-state"><p>No customer accounts yet.</p></div>}</div></div>;
}

function NotFound(){return <div className="not-found"><div className="eyebrow">A small detour</div><h1>That page isn't here.</h1><Link className="button button-dark" to="/">Back to the beginning <Icon name="arrow"/></Link></div>;}

export default function App() { return <Routes><Route element={<Layout/>}><Route index element={<Home/>}/><Route path="products" element={<Products/>}/><Route path="products/:id" element={<ProductDetails/>}/><Route path="login" element={<AuthPage/>}/><Route path="register" element={<AuthPage register/>}/><Route element={<Guard/>}><Route path="cart" element={<CartPage/>}/><Route path="checkout" element={<Checkout/>}/><Route path="payment/:paymentId" element={<PaymentResult/>}/><Route path="orders" element={<Orders/>}/><Route path="profile" element={<Profile/>}/></Route><Route element={<Guard admin/>}><Route path="admin" element={<AdminHome/>}/><Route path="admin/products" element={<AdminProducts/>}/><Route path="admin/categories" element={<AdminCategories/>}/><Route path="admin/orders" element={<AdminOrders/>}/><Route path="admin/customers" element={<AdminCustomers/>}/></Route><Route path="*" element={<NotFound/>}/></Route></Routes>; }
