import Intro from '../../components/Intro';
import Header from '../../components/Header';
import SelectPlatformClient from '../../components/SelectPlatformClient';

function SelectPlatform() {
  
  return (
    <>
     <div
      className="fixed inset-0 -z-10 bg-cover bg-center"
      style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <div>
          <Intro>
            <Header />
            {/* <SelectPlatformClient /> */}
          </Intro>
        </div>
    </>
  );
}
export default SelectPlatform;
