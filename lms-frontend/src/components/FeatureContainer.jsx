import "../styles/featureContainer.css";

const FeatureContainer = ({title,description,imgSrc, imgAlt}) =>{
    return(
        <div className="feature-container">
            <div className="text-container-start">
                <h2>{title}</h2>
                <p>{description}</p>
                </div>
                <div className="image-container">
                    <img src={imgSrc} alt={imgAlt} className="icon-class"/>
            </div>
        </div>
    );
}

export default FeatureContainer;